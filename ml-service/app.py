"""
University Academic Intelligence Platform - Python ML Microservice (v2.0)
Serves calibrated Scikit-learn ensemble models over HTTP REST on port 8000.
All predictions are strictly deterministic for identical input academic features.
"""

import os
import json
import joblib
import numpy as np
from flask import Flask, request, jsonify
from flask_cors import CORS

from features import build_feature_frame

app = Flask(__name__)
CORS(app)

BASE_DIR = os.path.dirname(os.path.abspath(__file__))
MODELS_DIR = os.path.join(BASE_DIR, 'models')

dropout_model_path = os.path.join(MODELS_DIR, 'dropout_model.pkl')
placement_model_path = os.path.join(MODELS_DIR, 'placement_model.pkl')
metadata_path = os.path.join(MODELS_DIR, 'feature_metadata.json')

dropout_model = None
placement_model = None
metadata = {}

if os.path.exists(dropout_model_path) and os.path.exists(placement_model_path):
    dropout_model = joblib.load(dropout_model_path)
    placement_model = joblib.load(placement_model_path)
    if os.path.exists(metadata_path):
        with open(metadata_path, 'r') as f:
            metadata = json.load(f)
    print("Calibrated Scikit-Learn ensemble models successfully loaded into microservice.")
else:
    print("WARNING: Model files not found. Run train_models.py first.")


def compute_deterministic_fallback(cgpa, attendance, backlogs, total_credits, earned_credits, avg_marks):
    credit_ratio = min(1.0, max(0.0, earned_credits / max(total_credits, 1)))
    att_deficit = max(0.0, 75.0 - attendance)

    dropout_logits = (
        -2.25
        + 0.095 * (75.0 - attendance)
        + 0.08 * att_deficit
        + 0.85 * (7.2 - cgpa)
        + 1.75 * backlogs
        + 0.025 * (66.0 - avg_marks)
        + 1.00 * (1.0 - credit_ratio)
    )
    placement_logits = (
        0.55
        + 1.05 * (cgpa - 7.3)
        + 0.04 * (attendance - 76.0)
        - 0.75 * backlogs
        + 0.03 * (avg_marks - 70.0)
        + 0.40 * (credit_ratio - 0.90)
    )
    dropout_prob = float(np.clip(1.0 / (1.0 + np.exp(-dropout_logits)), 0.02, 0.96))
    placement_prob = float(np.clip(1.0 / (1.0 + np.exp(-placement_logits)), 0.03, 0.97))
    return dropout_prob, placement_prob


@app.route('/health', methods=['GET'])
def health():
    return jsonify({
        "status": "UP",
        "service": "University Academic Intelligence Platform - Python ML Service",
        "version": metadata.get("model_version", "2.0.0-calibrated-ensemble"),
        "models_loaded": dropout_model is not None and placement_model is not None,
        "framework": "Scikit-Learn 1.6.1 + Flask 3.1.0",
        "dropout_metrics": metadata.get("dropout_metrics", {}),
        "placement_metrics": metadata.get("placement_metrics", {}),
    }), 200


@app.route('/predict', methods=['POST'])
def predict():
    try:
        data = request.get_json(force=True)
        if not data:
            return jsonify({"error": "No JSON payload provided"}), 400

        student_id = str(data.get('studentId', 'UNKNOWN'))
        cgpa = float(np.clip(float(data.get('currentCgpa', 7.0)), 0.0, 10.0))
        attendance = float(np.clip(float(data.get('attendancePercentage', 75.0)), 0.0, 100.0))
        backlogs = max(0, int(data.get('backlogCount', 0)))
        semester = min(12, max(1, int(data.get('semester', 1))))
        total_credits = max(1, int(data.get('totalCredits', semester * 22)))
        earned_credits = min(total_credits, max(0, int(data.get('earnedCredits', total_credits))))
        avg_marks = float(np.clip(float(data.get('averageSubjectMarks', cgpa * 9.5)), 0.0, 100.0))

        features_df = build_feature_frame([{
            'currentCgpa': round(cgpa, 2),
            'attendancePercentage': round(attendance, 1),
            'backlogCount': backlogs,
            'semester': semester,
            'totalCredits': total_credits,
            'earnedCredits': earned_credits,
            'averageSubjectMarks': round(avg_marks, 1),
        }])

        if dropout_model is not None and placement_model is not None:
            dropout_prob = float(np.clip(dropout_model.predict_proba(features_df)[0][1], 0.02, 0.96))
            placement_prob = float(np.clip(placement_model.predict_proba(features_df)[0][1], 0.03, 0.97))
            model_type = f"SCIKIT_LEARN_CALIBRATED_ENSEMBLE ({metadata.get('model_version', 'v2.0')})"
        else:
            dropout_prob, placement_prob = compute_deterministic_fallback(
                cgpa, attendance, backlogs, total_credits, earned_credits, avg_marks
            )
            model_type = "INTERNAL_STATISTICAL_HEURISTIC"

        dropout_prob = round(dropout_prob, 2)
        placement_prob = round(placement_prob, 2)

        if dropout_prob > 0.65:
            risk_level = "HIGH"
        elif dropout_prob > 0.35:
            risk_level = "MODERATE"
        else:
            risk_level = "LOW"

        # Deterministic, ordered explainable contributing factors
        factors = []
        if attendance < 75.0:
            factors.append(f"Attendance at {attendance:.1f}% is below the university 75% cutoff (increases risk)")
        else:
            factors.append(f"Attendance at {attendance:.1f}% satisfies the 75% eligibility requirement (+stability)")

        if backlogs > 0:
            factors.append(f"{backlogs} active backlog course(s) impacting credit completion & placement eligibility")
        else:
            factors.append("Zero active backlogs maintained (+placement eligibility)")

        if cgpa >= 8.0:
            factors.append(f"Strong CGPA ({cgpa:.2f}) qualifies for premier campus recruitment drives")
        elif cgpa >= 7.0:
            factors.append(f"Solid CGPA ({cgpa:.2f}); incremental improvement strengthens top-tier shortlisting")
        else:
            factors.append(f"CGPA ({cgpa:.2f}) is below standard placement cutoffs; academic mentoring advised")

        if avg_marks < 55.0:
            factors.append(f"Course marks average ({avg_marks:.1f}%) requires targeted subject remediation")
        elif avg_marks >= 80.0:
            factors.append(f"Strong subject mastery ({avg_marks:.1f}% average marks)")

        # Tailored deterministic recommendation
        if risk_level == "HIGH":
            rec = (
                f"Immediate intervention advised: {backlogs} backlog(s), {attendance:.1f}% attendance, "
                f"and {cgpa:.2f} CGPA indicate high attrition vulnerability. Schedule faculty mentor review."
            )
        elif risk_level == "MODERATE":
            rec = (
                f"Borderline risk profile: raise attendance above 80% (currently {attendance:.1f}%) "
                f"and clear active backlog(s) to restore strong placement readiness ({placement_prob * 100:.0f}%)."
            )
        else:
            rec = (
                f"Stable academic trajectory with {placement_prob * 100:.0f}% estimated placement readiness. "
                f"Continue consistent attendance and technical skill certifications."
            )

        response = {
            "studentId": student_id,
            "dropoutRisk": dropout_prob,
            "placementProbability": placement_prob,
            "riskLevel": risk_level,
            "recommendation": rec,
            "modelType": model_type,
            "contributingFactors": factors,
        }

        return jsonify(response), 200

    except Exception as e:
        return jsonify({"error": str(e)}), 500


if __name__ == '__main__':
    print("Starting University Academic Intelligence ML Microservice on port 8000...")
    app.run(host='0.0.0.0', port=8000, debug=False)
