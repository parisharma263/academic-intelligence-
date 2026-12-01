"""
University Academic Intelligence Platform - ML Model Training Pipeline (v2.0)
Trains calibrated Scikit-Learn ensemble models:
1. Dropout Risk Predictor (Calibrated RandomForest + GradientBoosting Ensemble)
2. Placement Probability Estimator (Calibrated RandomForest + GradientBoosting Ensemble)
Saves trained artifacts and calibration metrics to ml-service/models/.
"""

import os
import json
import numpy as np
import pandas as pd
from sklearn.ensemble import RandomForestClassifier, GradientBoostingClassifier, VotingClassifier
from sklearn.calibration import CalibratedClassifierCV
from sklearn.model_selection import train_test_split
from sklearn.metrics import accuracy_score, roc_auc_score, brier_score_loss
import joblib

from features import RAW_FEATURE_COLS, MODEL_FEATURE_COLS, build_feature_frame

MODEL_VERSION = "2.0.0-calibrated-ensemble"


def generate_academic_benchmark_dataset(n_samples=6000, random_seed=42):
    rng = np.random.default_rng(random_seed)

    # Mix general cohort + boundary/at-risk cases so decision boundaries are well covered
    n_general = int(n_samples * 0.65)
    n_boundary = n_samples - n_general

    cgpa_gen = np.clip(rng.normal(loc=7.55, scale=1.05, size=n_general), 4.0, 9.95)
    att_gen = np.clip(rng.normal(loc=79.5, scale=11.0, size=n_general), 38.0, 99.5)
    bl_gen = rng.choice([0, 1, 2, 3, 4], size=n_general, p=[0.58, 0.22, 0.12, 0.05, 0.03])

    # Boundary & at-risk stratified samples (CGPA 5.2-8.0, Attendance 58-85%, Backlogs 0-3)
    cgpa_bnd = np.clip(rng.uniform(5.2, 8.0, size=n_boundary), 4.0, 9.8)
    att_bnd = np.clip(rng.uniform(58.0, 85.0, size=n_boundary), 38.0, 99.5)
    bl_bnd = rng.choice([0, 1, 2, 3], size=n_boundary, p=[0.22, 0.40, 0.26, 0.12])

    cgpa = np.concatenate([cgpa_gen, cgpa_bnd])
    attendance = np.concatenate([att_gen, att_bnd])
    backlogs = np.concatenate([bl_gen, bl_bnd])
    semester = rng.choice([1, 2, 3, 4, 5, 6, 7, 8], size=n_samples)
    total_credits = semester * 22
    earned_credits = np.maximum(0, total_credits - (backlogs * 4))

    avg_marks = np.clip(
        (cgpa * 9.35) - (backlogs * 2.2) + rng.normal(0, 3.5, size=n_samples),
        32.0,
        98.5,
    )

    credit_ratio = earned_credits / np.maximum(total_credits, 1)
    att_deficit = np.maximum(0.0, 75.0 - attendance)

    # Target 1: Dropout / Academic Intervention Risk Ground Truth
    # Centered so:
    # - 0 backlogs, >=80% att, >=7.8 CGPA -> ~5-18% (LOW)
    # - 1 backlog OR borderline <75% att (71-78%) & ~7.1-7.4 CGPA -> ~38-55% (MODERATE)
    # - >=2 backlogs + <70% att + <6.4 CGPA -> ~70-90% (HIGH)
    dropout_logits = 1.25 * (
        -2.25
        + 0.095 * (75.0 - attendance)
        + 0.08 * att_deficit
        + 0.85 * (7.2 - cgpa)
        + 1.75 * backlogs
        + 0.025 * (66.0 - avg_marks)
        + 1.00 * (1.0 - credit_ratio)
    )
    dropout_prob = 1.0 / (1.0 + np.exp(-dropout_logits))
    dropout_label = (rng.random(n_samples) < dropout_prob).astype(int)

    # Target 2: Placement Readiness Ground Truth
    placement_logits = 1.45 * (
        0.55
        + 1.05 * (cgpa - 7.3)
        + 0.04 * (attendance - 76.0)
        - 0.75 * backlogs
        + 0.03 * (avg_marks - 70.0)
        + 0.40 * (credit_ratio - 0.90)
    )
    placement_prob = 1.0 / (1.0 + np.exp(-placement_logits))
    placement_label = (rng.random(n_samples) < placement_prob).astype(int)

    raw_df = pd.DataFrame({
        'currentCgpa': np.round(cgpa, 2),
        'attendancePercentage': np.round(attendance, 1),
        'backlogCount': backlogs,
        'semester': semester,
        'totalCredits': total_credits,
        'earnedCredits': earned_credits,
        'averageSubjectMarks': np.round(avg_marks, 1),
    })

    return raw_df, dropout_label, placement_label


def build_calibrated_ensemble():
    rf = RandomForestClassifier(
        n_estimators=120,
        max_depth=8,
        min_samples_leaf=6,
        random_state=42,
        n_jobs=1,
    )
    gb = GradientBoostingClassifier(
        n_estimators=120,
        max_depth=4,
        learning_rate=0.05,
        subsample=0.85,
        random_state=42,
    )
    voting = VotingClassifier(
        estimators=[('rf', rf), ('gb', gb)],
        voting='soft',
        weights=[1, 1],
    )
    return CalibratedClassifierCV(estimator=voting, method='sigmoid', cv=5)


def train_and_export_models():
    models_dir = os.path.join(os.path.dirname(__file__), 'models')
    os.makedirs(models_dir, exist_ok=True)

    print("Generating stratified academic benchmark dataset (N=6000)...")
    raw_df, y_dropout, y_placement = generate_academic_benchmark_dataset()
    X = build_feature_frame(raw_df)

    X_train, X_test, y_d_train, y_d_test, y_p_train, y_p_test = train_test_split(
        X, y_dropout, y_placement, test_size=0.2, random_state=42
    )

    print("Training Calibrated Dropout Risk Ensemble...")
    dropout_model = build_calibrated_ensemble()
    dropout_model.fit(X_train, y_d_train)
    d_probs = dropout_model.predict_proba(X_test)[:, 1]
    d_preds = (d_probs >= 0.5).astype(int)
    d_acc = accuracy_score(y_d_test, d_preds)
    d_auc = roc_auc_score(y_d_test, d_probs)
    d_brier = brier_score_loss(y_d_test, d_probs)
    print(f"Dropout Model -> Accuracy: {d_acc:.3f}, ROC-AUC: {d_auc:.3f}, Brier: {d_brier:.4f}")

    print("Training Calibrated Placement Readiness Ensemble...")
    placement_model = build_calibrated_ensemble()
    placement_model.fit(X_train, y_p_train)
    p_probs = placement_model.predict_proba(X_test)[:, 1]
    p_preds = (p_probs >= 0.5).astype(int)
    p_acc = accuracy_score(y_p_test, p_preds)
    p_auc = roc_auc_score(y_p_test, p_probs)
    p_brier = brier_score_loss(y_p_test, p_probs)
    print(f"Placement Model -> Accuracy: {p_acc:.3f}, ROC-AUC: {p_auc:.3f}, Brier: {p_brier:.4f}")

    rf_d_imp = RandomForestClassifier(n_estimators=200, max_depth=8, min_samples_leaf=6, random_state=42).fit(X_train, y_d_train)
    rf_p_imp = RandomForestClassifier(n_estimators=200, max_depth=8, min_samples_leaf=6, random_state=42).fit(X_train, y_p_train)

    joblib.dump(dropout_model, os.path.join(models_dir, 'dropout_model.pkl'), compress=3)
    joblib.dump(placement_model, os.path.join(models_dir, 'placement_model.pkl'), compress=3)

    metadata = {
        'model_version': MODEL_VERSION,
        'raw_feature_cols': RAW_FEATURE_COLS,
        'feature_cols': MODEL_FEATURE_COLS,
        'dropout_metrics': {'accuracy': round(d_acc, 3), 'roc_auc': round(d_auc, 3), 'brier_score': round(d_brier, 4)},
        'placement_metrics': {'accuracy': round(p_acc, 3), 'roc_auc': round(p_auc, 3), 'brier_score': round(p_brier, 4)},
        'dropout_importances': dict(zip(MODEL_FEATURE_COLS, [round(float(v), 4) for v in rf_d_imp.feature_importances_])),
        'placement_importances': dict(zip(MODEL_FEATURE_COLS, [round(float(v), 4) for v in rf_p_imp.feature_importances_])),
    }

    with open(os.path.join(models_dir, 'feature_metadata.json'), 'w') as f:
        json.dump(metadata, f, indent=2)

    print(f"Refined calibrated ensemble artifacts written to: {models_dir}")


if __name__ == '__main__':
    train_and_export_models()
