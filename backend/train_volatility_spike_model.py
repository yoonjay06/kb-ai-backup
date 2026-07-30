"""
Tradeon - VolatilitySpikePredictor 학습 스크립트 (다통화 풀링 버전)
=================================================================

목적:
    ExchangeRateCache(실제 ECOS 데이터)를 이용해 "향후 5일 내 급등확률"을
    예측하는 로지스틱회귀 모델을 1회 학습하고, VolatilitySpikePredictor.java에
    바로 붙여넣을 수 있는 계수(WEIGHTS)를 출력한다.

    ** 실시간 학습 서버가 아님 ** — 로컬에서 1회만 실행해서 계수 4개만 뽑는 용도.

    v2 변경사항: USD 단독(276건)으로는 학습 샘플이 너무 적어(급등 사례 24건)
    신뢰할 만한 성능이 안 나와서, USD/JPY/CNY를 함께 풀링해 학습 샘플을
    실질적으로 늘림. 세 통화 모두 원/화폐 환율의 일간 변동률(%) 기준으로
    피처를 만들기 때문에 단위(JPY 100엔 단위 등)와 무관하게 그대로 풀링 가능.

피처 (Notion Phase 9 - 3단계 스펙 그대로):
    x1 = 최근 5일 평균 변동률 (recent_avg_return)
    x2 = 추세방향        (trend_direction: 최근 5일 전 대비 상승=1 / 하락=-1)
    x3 = 직전 VaR값       (recent_var_95: 과거 20일 윈도우 Historical VaR 95%)

레이블 (원래 설계문서 정의로 확정):
    y = 향후 5일 수익률의 연환산 변동성이 15%를 초과하면 1, 아니면 0

실행 방법 (재원 로컬 환경, DB에 실제 데이터가 있는 상태에서):
    pip install pandas scikit-learn psycopg2-binary sqlalchemy --break-system-packages

    # 먼저 서버 켜고 세 통화 다 백필해두기 (한 번씩만 하면 됨)
    #   /api/admin/backfill-rates?currency=USD&days=250
    #   /api/admin/backfill-rates?currency=JPY&days=250
    #   /api/admin/backfill-rates?currency=CNY&days=250

    python train_volatility_spike_model.py --currencies USD,JPY,CNY

환경변수는 기존 ~/.bashrc에 등록된 것 그대로 재사용:
    DB_USERNAME, DB_PASSWORD, DB_HOST(기본 localhost), DB_PORT(기본 5432), DB_NAME(기본 tradeon)
"""

import argparse
import os
import sys

import numpy as np
import pandas as pd
from sklearn.linear_model import LogisticRegression
from sklearn.metrics import roc_auc_score
from sklearn.model_selection import TimeSeriesSplit

STAT_CODE = "731Y001"          # 일별 주요국 통화 대원화환율
LOOKBACK_WINDOW = 20           # VaR 계산에 쓰는 과거 윈도우(영업일)
FORWARD_WINDOW = 5             # "향후 5일" 정의
SPIKE_THRESHOLD = 0.15         # 연환산 변동성 15% 초과 여부 (원래 설계문서 정의로 확정)
TRADING_DAYS = 252

CURRENCY_ITEM_CODES = {
    "USD": "0000001",
    "JPY": "0000002",
    "CNY": "0000053",
}


# ---------------------------------------------------------------------------
# 1. 데이터 로드
# ---------------------------------------------------------------------------
def load_rate_series(item_code: str) -> pd.DataFrame:
    """exchange_rate_cache에서 특정 통화의 rate_date/rate 시계열을 오름차순으로 로드."""
    from sqlalchemy import create_engine, text

    host = os.environ.get("DB_HOST", "localhost")
    port = os.environ.get("DB_PORT", "5432")
    name = os.environ.get("DB_NAME", "tradeon")
    user = os.environ["DB_USERNAME"]
    pwd = os.environ["DB_PASSWORD"]

    url = f"postgresql+psycopg2://{user}:{pwd}@{host}:{port}/{name}"
    engine = create_engine(url)

    query = text(
        """
        SELECT rate_date, rate
        FROM exchange_rate_cache
        WHERE stat_code = :stat_code AND item_code = :item_code
        ORDER BY rate_date ASC
        """
    )
    with engine.connect() as conn:
        df = pd.read_sql(query, conn, params={"stat_code": STAT_CODE, "item_code": item_code})

    if df.empty:
        raise RuntimeError(
            f"exchange_rate_cache에 stat_code={STAT_CODE}, item_code={item_code} 데이터가 없음. "
            "먼저 서버의 /api/admin/backfill-rates로 해당 통화를 채워야 함."
        )
    df["rate_date"] = pd.to_datetime(df["rate_date"])
    return df.reset_index(drop=True)


# ---------------------------------------------------------------------------
# 2. 피처/레이블 생성 (통화 하나짜리 시계열 -> 피처프레임)
# ---------------------------------------------------------------------------
def build_feature_frame(df: pd.DataFrame, currency: str = "USD") -> pd.DataFrame:
    """
    df: columns = [rate_date, rate], rate_date 오름차순 정렬되어 있어야 함.
    반환: [rate_date, currency, recent_avg_return, trend_direction, recent_var_95, label]
    """
    df = df.copy()
    df["daily_return"] = df["rate"].pct_change()

    n = len(df)
    rows = []

    for t in range(LOOKBACK_WINDOW, n - FORWARD_WINDOW):
        recent_returns = df["daily_return"].iloc[t - 4 : t + 1]
        recent_avg_return = recent_returns.mean()

        rate_now = df["rate"].iloc[t]
        rate_5d_ago = df["rate"].iloc[t - 5]
        trend_direction = np.sign(rate_now - rate_5d_ago)

        window_returns = df["daily_return"].iloc[t - LOOKBACK_WINDOW + 1 : t + 1].dropna()
        if len(window_returns) < LOOKBACK_WINDOW - 2:
            continue
        var_95 = -np.percentile(window_returns, 5)

        forward_returns = df["daily_return"].iloc[t + 1 : t + 1 + FORWARD_WINDOW]
        if len(forward_returns) < FORWARD_WINDOW:
            continue
        forward_annualized_vol = forward_returns.std() * np.sqrt(TRADING_DAYS)
        label = int(forward_annualized_vol > SPIKE_THRESHOLD)

        rows.append(
            {
                "rate_date": df["rate_date"].iloc[t],
                "currency": currency,
                "recent_avg_return": recent_avg_return,
                "trend_direction": trend_direction,
                "recent_var_95": var_95,
                "label": label,
            }
        )

    feature_df = pd.DataFrame(rows).dropna()
    return feature_df


def build_pooled_feature_frame(currencies: list[str]) -> pd.DataFrame:
    """여러 통화의 피처프레임을 만들어 합치고, 날짜순으로 정렬해서 반환."""
    frames = []
    for currency in currencies:
        item_code = CURRENCY_ITEM_CODES[currency]
        df = load_rate_series(item_code)
        print(f"  [{currency}] 로드된 원본 데이터: {len(df)}건 ({df['rate_date'].min().date()} ~ {df['rate_date'].max().date()})")
        feat = build_feature_frame(df, currency=currency)
        print(f"  [{currency}] 피처/레이블 생성: {len(feat)}건 (급등 {feat['label'].sum()}건)")
        frames.append(feat)

    pooled = pd.concat(frames, ignore_index=True)
    pooled = pooled.sort_values("rate_date").reset_index(drop=True)
    return pooled


# ---------------------------------------------------------------------------
# 3. 평가: 시계열 교차검증 (단일 분할보다 훨씬 안정적인 AUC 추정)
# ---------------------------------------------------------------------------
def cross_validated_auc(feature_df: pd.DataFrame, n_splits: int = 5) -> None:
    X = feature_df[["recent_avg_return", "trend_direction", "recent_var_95"]].values
    y = feature_df["label"].values

    tscv = TimeSeriesSplit(n_splits=n_splits)
    aucs = []
    fold_details = []

    for fold_idx, (train_idx, test_idx) in enumerate(tscv.split(X), start=1):
        X_train, X_test = X[train_idx], X[test_idx]
        y_train, y_test = y[train_idx], y[test_idx]

        if len(set(y_train)) < 2 or len(set(y_test)) < 2:
            fold_details.append((fold_idx, len(train_idx), len(test_idx), None, "레이블 한쪽뿐 - 스킵"))
            continue

        model = LogisticRegression(class_weight="balanced")
        model.fit(X_train, y_train)
        y_proba = model.predict_proba(X_test)[:, 1]
        auc = roc_auc_score(y_test, y_proba)
        aucs.append(auc)
        fold_details.append((fold_idx, len(train_idx), len(test_idx), auc, ""))

    print("=" * 60)
    print(f"시계열 교차검증 ({n_splits}-fold) — 단일 분할보다 안정적인 성능 추정")
    print("-" * 60)
    for fold_idx, n_train, n_test, auc, note in fold_details:
        auc_str = f"{auc:.4f}" if auc is not None else "N/A"
        print(f"  fold {fold_idx}: train={n_train:>3}, test={n_test:>3}, AUC={auc_str}  {note}")

    if aucs:
        print("-" * 60)
        print(f"평균 AUC-ROC: {np.mean(aucs):.4f}  (표준편차: {np.std(aucs):.4f}, 유효 fold 수: {len(aucs)})")
        print(
            "참고: fold마다 급등 사례 수가 적어 fold별 AUC 변동이 클 수 있음 — "
            "평균값과 표준편차를 함께 보고 판단할 것"
        )
    else:
        print("[경고] 모든 fold에서 레이블이 한쪽으로 쏠려 AUC 계산 불가")
    print("=" * 60)


# ---------------------------------------------------------------------------
# 4. 최종 배포용 모델: 전체(풀링) 데이터로 1회 학습
# ---------------------------------------------------------------------------
def train_final_model(feature_df: pd.DataFrame) -> None:
    X = feature_df[["recent_avg_return", "trend_direction", "recent_var_95"]].values
    y = feature_df["label"].values

    model = LogisticRegression(class_weight="balanced")
    model.fit(X, y)

    intercept = model.intercept_[0]
    w1, w2, w3 = model.coef_[0]

    print("Java에 붙여넣을 계수 (VolatilitySpikePredictor.java, 통화풀링 전체데이터로 최종학습):")
    print(
        f"""
    // sklearn LogisticRegression 학습 결과 ({pd.Timestamp.today().date()} 기준, USD/JPY/CNY 풀링 실데이터, class_weight=balanced)
    // sigmoid(WEIGHTS[0] + WEIGHTS[1]*x1 + WEIGHTS[2]*x2 + WEIGHTS[3]*x3)
    // x1=최근5일평균변동률, x2=추세방향(-1/0/1), x3=직전VaR(95%)
    private static final double[] WEIGHTS = {{
        {intercept:.6f}, {w1:.6f}, {w2:.6f}, {w3:.6f}
    }};
"""
    )


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument(
        "--currencies",
        default="USD,JPY,CNY",
        help="풀링해서 학습할 통화 목록, 콤마로 구분 (기본값: USD,JPY,CNY)",
    )
    args = parser.parse_args()
    currencies = [c.strip().upper() for c in args.currencies.split(",")]

    for c in currencies:
        if c not in CURRENCY_ITEM_CODES:
            print(f"[에러] 지원하지 않는 통화: {c} (지원: {list(CURRENCY_ITEM_CODES.keys())})", file=sys.stderr)
            sys.exit(1)

    print(f"통화 {currencies} 풀링해서 로드 중...")
    feature_df = build_pooled_feature_frame(currencies)
    print(f"풀링 완료 — 총 {len(feature_df)}건 (급등 {feature_df['label'].sum()}건, {feature_df['label'].mean():.1%})")

    if len(feature_df) < 30:
        print(f"[경고] 학습 샘플이 {len(feature_df)}건뿐 — 너무 적음.", file=sys.stderr)

    if feature_df["label"].nunique() < 2:
        print("[경고] 레이블이 한쪽 클래스밖에 없음.", file=sys.stderr)
        sys.exit(1)

    cross_validated_auc(feature_df, n_splits=5)
    train_final_model(feature_df)


if __name__ == "__main__":
    main()