export function cleanReportLine(line) {
    return line
        .replace(/^#{1,6}\s*/, '')
        .replace(/^\*\s*/, '')
        .replace(/\*\*/g, '')
        .trim();
}

export function removeTodayActionSection(lines) {
    let skipping = false;

    return lines.filter((line) => {
        const isNumberedHeading = /^\d+\.\s/.test(line);
        const isTodayActionHeading = /^\d+\.\s*오늘\s*(해야\s*)?할\s*일/.test(line);

        if (isTodayActionHeading) {
            skipping = true;
            return false;
        }

        if (skipping && isNumberedHeading) {
            skipping = false;
        }

        return !skipping;
    });
}

export function renumberReportSections(lines) {
    let sectionNumber = 0;

    return lines.map((line) => {
        const heading = line.match(/^\d+\.\s*(.+)$/);
        if (!heading) {
            return line;
        }
        sectionNumber += 1;
        return `${sectionNumber}. ${heading[1]}`;
    });
}

export function prepareReportLines(text) {
    const lines = String(text ?? '')
        .split('\n')
        .map(cleanReportLine)
        .filter(Boolean);

    return renumberReportSections(removeTodayActionSection(lines));
}
