"""
Shared deterministic feature engineering for the University Academic Intelligence ML service.
Preserves the exact 7 external REST API inputs while deriving institutional domain features.
"""

import pandas as pd
import numpy as np

RAW_FEATURE_COLS = [
    'currentCgpa',
    'attendancePercentage',
    'backlogCount',
    'semester',
    'totalCredits',
    'earnedCredits',
    'averageSubjectMarks',
]

MODEL_FEATURE_COLS = RAW_FEATURE_COLS + [
    'creditCompletionRatio',
    'attendanceDeficit',
    'cgpaShortfall',
    'compositeRiskSignal',
]


def build_feature_frame(records) -> pd.DataFrame:
    """
    Accepts a DataFrame or list of dicts with RAW_FEATURE_COLS and returns a DataFrame
    with MODEL_FEATURE_COLS in deterministic column order.
    """
    df = pd.DataFrame(records).copy()
    for col in RAW_FEATURE_COLS:
        if col not in df.columns:
            raise ValueError(f"Missing required feature column: {col}")

    df['currentCgpa'] = pd.to_numeric(df['currentCgpa'], errors='coerce').fillna(7.0).clip(0.0, 10.0)
    df['attendancePercentage'] = pd.to_numeric(df['attendancePercentage'], errors='coerce').fillna(75.0).clip(0.0, 100.0)
    df['backlogCount'] = pd.to_numeric(df['backlogCount'], errors='coerce').fillna(0).clip(0, 20).astype(int)
    df['semester'] = pd.to_numeric(df['semester'], errors='coerce').fillna(1).clip(1, 12).astype(int)
    df['totalCredits'] = pd.to_numeric(df['totalCredits'], errors='coerce').fillna(df['semester'] * 22).clip(1, 300)
    df['earnedCredits'] = pd.to_numeric(df['earnedCredits'], errors='coerce').fillna(df['totalCredits']).clip(0, 300)
    df['averageSubjectMarks'] = pd.to_numeric(df['averageSubjectMarks'], errors='coerce').fillna(df['currentCgpa'] * 9.5).clip(0.0, 100.0)

    # Derived institutional domain features
    df['creditCompletionRatio'] = np.clip(df['earnedCredits'] / np.maximum(df['totalCredits'], 1), 0.0, 1.0)
    df['attendanceDeficit'] = np.maximum(0.0, 75.0 - df['attendancePercentage'])
    df['cgpaShortfall'] = np.maximum(0.0, 7.0 - df['currentCgpa'])
    df['compositeRiskSignal'] = (
        1.4 * df['backlogCount']
        + 0.14 * df['attendanceDeficit']
        + 1.3 * df['cgpaShortfall']
        + 0.05 * np.maximum(0.0, 60.0 - df['averageSubjectMarks'])
    )

    return df[MODEL_FEATURE_COLS]
