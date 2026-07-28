export function getHedgeBadgeText(managedStatus, recommendedHedgeRatioPct) {
    if (!managedStatus?.status) {
        return `${recommendedHedgeRatioPct ?? 0}% 헤지 검토`;
    }

    if (managedStatus.status === 'stable') {
        return '모니터링 중심';
    }
    if (managedStatus.status === 'caution') {
        return '40% 부분 헤지 검토';
    }
    if (managedStatus.status === 'risk') {
        return '70~80% 적극 헤지 검토';
    }
    return `${recommendedHedgeRatioPct ?? 0}% 헤지 검토`;
}
