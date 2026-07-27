export function documentChecklistKey(productKey, documentName) {
    return `${productKey}::${documentName}`;
}

export function calculateDocumentReadinessForTrade(trade, checklistItems = [], products = []) {
    const applicableProducts = products.filter((product) => (
        product.trade_type === trade.tradeType || product.trade_type === 'both'
    ));
    const requiredKeys = Array.from(new Set(applicableProducts.flatMap((product) => (
        product.document_checklist.map((documentName) => documentChecklistKey(product.id, documentName))
    ))));
    const checkedKeys = new Set(
        checklistItems
            .filter((item) => item.checked)
            .map((item) => documentChecklistKey(item.productKey, item.documentName))
    );
    const prepared = requiredKeys.filter((key) => checkedKeys.has(key)).length;
    const total = requiredKeys.length;

    return {
        prepared,
        total,
        percentage: total > 0 ? Math.round((prepared / total) * 100) : 0,
    };
}
