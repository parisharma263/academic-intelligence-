"""
University Academic Intelligence Platform - ML Model Training Pipeline
Trains dual Scikit-Learn classification engines:
1. Dropout Risk Predictor (Random Forest Classifier)
2. Placement Probability Estimator (Random Forest Classifier)
Saves models to ml-service/models/ directory.
"""

import os
import json
import numpy as np
import pandas as pd
from sklearn.ensemble import RandomForestClassifier
from sklearn.model_selection import train_test_split
from sklearn.metrics import classification_report, roc_auc_score, accuracy_score
import joblib

def generate_synthetic_academic_dataset(n_samples=1200, random_seed=42):
    np.random.seed(random_seed)
    
    # Generate realistic feature distributions
    cgpa = np.clip(np.random.normal(loc=7.4, scale=1.1, size=n_samples), 4.0, 9.9)
    attendance = np.clip(np.random.normal(loc=78.0, scale=11.5, size=n_samples), 35.0, 99.0)
    
    # Backlogs are skewed: most have 0, some have 1-2, few have 3+
    backlog_probs = [0.65, 0.18, 0.10, 0.05, 0.02]
    backlogs = np.random.choice([0, 1, 2, 3, 4], size=n_samples, p=backlog_probs)
    
    semester = np.random.choice([3, 4, 5, 6, 7, 8], size=n_samples)
    total_credits = semester * 22
    earned_credits = np.maximum(0, total_credits - (backlogs * 4))
    
    # Subject marks correlated with CGPA
    avg_marks = np.clip((cgpa * 9.5) + np.random.normal(0, 4.0, size=n_samples), 35.0, 98.0)
    
    # Target 1: Dropout Risk (Binary Ground Truth)
    # Higher risk if low attendance (<70%), low CGPA (<6.0), or multiple backlogs (>=2)
    dropout_logits = (
        -3.2 
        + 0.15 * (75.0 - attendance) 
        + 1.8 * (6.5 - cgpa) 
        + 1.4 * backlogs 
        + 0.05 * (60.0 - avg_marks)
    )
    dropout_prob = 1.0 / (1.0 + np.exp(-dropout_logits))
    dropout_label = (np.random.rand(n_samples) < dropout_prob).astype(int)
    
    # Target 2: Placement Likelihood (Binary Ground Truth)
    # Higher probability for CGPA >= 7.5, zero backlogs, solid marks
    placement_logits = (
        -2.5 
        + 2.2 * (cgpa - 7.0) 
        + 0.08 * (attendance - 75.0) 
        - 2.4 * backlogs 
        + 0.06 * (avg_marks - 65.0)
    )
    placement_prob = 1.0 / (1.0 + np.exp(-placement_logits))
    placement_label = (np.random.rand(n_samples) < placement_prob).astype(int)
    
    df = pd.DataFrame({
        'currentCgpa': np.round(cgpa, 2),
        'attendancePercentage': np.round(attendance, 1),
        'backlogCount': backlogs,
        'semester': semester,
        'totalCredits': total_credits,
        'earnedCredits': earned_credits,
        'averageSubjectMarks': np.round(avg_marks, 1),
        'dropout': dropout_label,
        'placed': placement_label
    })
    
    return df

def train_and_export_models():
    models_dir = os.path.join(os.path.dirname(__file__), 'models')
    os.makedirs(models_dir, exist_ok=True)
    
    print("Generating simulated academic training dataset (N=1200)...")
    data = generate_synthetic_academic_dataset()
    
    feature_cols = [
        'currentCgpa',
        'attendancePercentage',
        'backlogCount',
        'semester',
        'totalCredits',
        'earnedCredits',
        'averageSubjectMarks'
    ]
    
    X = data[feature_cols]
    y_dropout = data['dropout']
    y_placement = data['placed']
    
    # Split
    X_train, X_test, y_d_train, y_d_test, y_p_train, y_p_test = train_test_split(
        X, y_dropout, y_placement, test_size=0.2, random_state=42
    )
    
    print("Training Dropout Risk Random Forest Classifier...")
    dropout_rf = RandomForestClassifier(n_estimators=100, max_depth=6, random_state=42)
    dropout_rf.fit(X_train, y_d_train)
    d_preds = dropout_rf.predict(X_test)
    d_acc = accuracy_score(y_d_test, d_preds)
    d_auc = roc_auc_score(y_d_test, dropout_rf.predict_proba(X_test)[:, 1])
    print(f"Dropout Model Test Accuracy: {d_acc:.3f}, ROC-AUC: {d_auc:.3f}")
    
    print("Training Placement Readiness Random Forest Classifier...")
    placement_rf = RandomForestClassifier(n_estimators=100, max_depth=6, random_state=42)
    placement_rf.fit(X_train, y_p_train)
    p_preds = placement_rf.predict(X_test)
    p_acc = accuracy_score(y_p_test, p_preds)
    p_auc = roc_auc_score(y_p_test, placement_rf.predict_proba(X_test)[:, 1])
    print(f"Placement Model Test Accuracy: {p_acc:.3f}, ROC-AUC: {p_auc:.3f}")
    
    # Export artifacts
    joblib.dump(dropout_rf, os.path.join(models_dir, 'dropout_model.pkl'))
    joblib.dump(placement_rf, os.path.join(models_dir, 'placement_model.pkl'))
    
    metadata = {
        'feature_cols': feature_cols,
        'dropout_metrics': {'accuracy': round(d_acc, 3), 'roc_auc': round(d_auc, 3)},
        'placement_metrics': {'accuracy': round(p_acc, 3), 'roc_auc': round(p_auc, 3)},
        'dropout_importances': dict(zip(feature_cols, [round(v, 4) for v in dropout_rf.feature_importances_])),
        'placement_importances': dict(zip(feature_cols, [round(v, 4) for v in placement_rf.feature_importances_]))
    }
    
    with open(os.path.join(models_dir, 'feature_metadata.json'), 'w') as f:
        json.dump(metadata, f, indent=2)
        
    print(f"Model artifacts successfully written to: {models_dir}")

if __name__ == '__main__':
    train_and_export_models()
