"""
University Academic Intelligence Platform - Python ML Microservice
Serves trained Scikit-learn models over HTTP REST on port 8000.
"""

import os
import json
import joblib
import numpy as np
import pandas as pd
from flask import Flask, request, jsonify
from flask_cors import CORS

app = Flask(__name__)
CORS(app)

BASE_DIR = os.path.dirname(os.path.abspath(__file__))
MODELS_DIR = os.path.join(BASE_DIR, 'models')

# Load models and metadata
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
    print("Scikit-Learn models successfully loaded into microservice.")
else:
    print("WARNING: Model files not found. Run train_models.py first.")

FEATURE_COLS = [
    'currentCgpa',
    'attendancePercentage',
    'backlogCount',
    'semester',
    'totalCredits',
    'earnedCredits',
    'averageSubjectMarks'
]

@app.route('/health', methods=['GET'])
def health():
    return jsonify({
        "status": "UP",
        "service": "University Academic Intelligence Platform - Python ML Service",
        "version": "1.0.0",
        "models_loaded": dropout_model is not None and placement_model is not None,
        "framework": "Scikit-Learn 1.6.1 + Flask 3.1.0"
    }), 200

@app.route('/predict', methods=['POST'])
def predict():
    try:
        data = request.get_json(force=True)
        if not data:
            return jsonify({"error": "No JSON payload provided"}), 400

        student_id = str(data.get('studentId', 'UNKNOWN'))
        cgpa = float(data.get('currentCgpa', 7.0))
        attendance = float(data.get('attendancePercentage', 75.0))
        backlogs = int(data.get('backlogCount', 0))
        semester = int(data.get('semester', 1))
        total_credits = int(data.get('totalCredits', semester * 22))
        earned_credits = int(data.get('earnedCredits', total_credits))
        avg_marks = float(data.get('averageSubjectMarks', cgpa * 9.5))

        features_df = pd.DataFrame([{
            'currentCgpa': cgpa,
            'attendancePercentage': attendance,
            'backlogCount': backlogs,
            'semester': semester,
            'totalCredits': total_credits,
            'earnedCredits': earned_credits,
            'averageSubjectMarks': avg_marks
        }])[FEATURE_COLS]

        if dropout_model is not None and placement_model is not None:
            dropout_prob = float(dropout_model.predict_proba(features_df)[0][1])
            placement_prob = float(placement_model.predict_proba(features_df)[0][1])
            model_type = "SCIKIT_LEARN_RANDOM_FOREST (Trained Model)"
        else:
            # Fallback heuristic if models missing
            dropout_prob = float(np.clip(0.50 + ((7.5 - cgpa) * 0.12) + ((75.0 - attendance) * 0.012) + (backlogs * 0.15), 0.05, 0.95))
            placement_prob = float(np.clip(0.50 + ((cgpa - 6.5) * 0.14) + ((attendance - 75.0) * 0.005) - (backlogs * 0.18), 0.05, 0.95))
            model_type = "INTERNAL_STATISTICAL_HEURISTIC"

        dropout_prob = round(dropout_prob, 2)
        placement_prob = round(placement_prob, 2)

        if dropout_prob > 0.65:
            risk_level = "HIGH"
        elif dropout_prob > 0.35:
            risk_level = "MODERATE"
        else:
            risk_level = "LOW"

        # Generate explainable contributing factors
        factors = []
        if attendance < 75.0:
            factors.append(f"Attendance at {attendance:.1f}% is below university 75% cutoff (-25% stability)")
        else:
            factors.append(f"Attendance at {attendance:.1f}% meets mandatory university requirements (+15% stability)")

        if backlogs > 0:
            factors.append(f"{backlogs} active backlog course(s) detected (-{backlogs * 18}% placement readiness)")
        else:
            factors.append("Zero active backlogs maintained (+20% placement eligibility)")

        if cgpa >= 8.0:
            factors.append(f"High CGPA ({cgpa:.2f}) qualifies for premier recruitment drives (+30% readiness)")
        elif cgpa < 6.5:
            factors.append(f"Borderline CGPA ({cgpa:.2f}) restricts placement opportunities")

        # Tailored recommendation
        if risk_level == "HIGH":
            rec = f"Critical academic intervention needed: Student has {backlogs} backlog(s) and {attendance:.1f}% attendance. Schedule urgent mentor meeting."
        elif risk_level == "MODERATE":
            rec = f"Moderate risk detected. Raise attendance to 80%+ and clear active backlog(s) before placement drive registration."
        else:
            rec = f"Healthy academic trajectory with {placement_prob * 100:.0f}% estimated placement likelihood. Pursue competitive technical certifications."

        response = {
            "studentId": student_id,
            "dropoutRisk": dropout_prob,
            "placementProbability": placement_prob,
            "riskLevel": risk_level,
            "recommendation": rec,
            "modelType": model_type,
            "contributingFactors": factors
        }

        return jsonify(response), 200

    except Exception as e:
        return jsonify({"error": str(e)}), 500

if __name__ == '__main__':
    print("Starting University Academic Intelligence ML Microservice on port 8000...")
    app.run(host='0.0.0.0', port=8000, debug=False)
