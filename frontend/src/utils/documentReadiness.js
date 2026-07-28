export function documentChecklistKey(productKey, documentName) {
    return `${productKey}::${documentName}`;
}

export function calculateDocumentReadinessForProduct(product, checklistItems = []) {
    const documents = product?.document_checklist ?? [];
    const checkedKeys = new Set(
        checklistItems
            .filter((item) => item.checked)
            .map((item) => documentChecklistKey(item.productKey, item.documentName))
    );
    const prepared = documents.filter((documentName) => (
        checkedKeys.has(documentChecklistKey(product.id, documentName))
    )).length;
    const total = documents.length;

    return {
        prepared,
        total,
        percentage: total > 0 ? Math.round((prepared / total) * 100) : 0,
    };
}
