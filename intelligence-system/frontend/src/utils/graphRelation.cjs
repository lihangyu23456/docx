const RECORD_LINK_LABELS = new Set(['涉及', '发生地', '发生时间'])

function escapeHtml(value) {
  return String(value ?? '')
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;')
    .replaceAll("'", '&#39;')
}

function relationshipColor(relationType) {
  if (['opposes', 'targets', '对立', '针对'].includes(relationType)) return '#C2413B'
  if (['allies_with', 'belongs_to', 'part_of', 'reports_to', '合作', '归属', '隶属', '汇报'].includes(relationType)) return '#23877A'
  if (['located_in', 'record_location', '位于', '发生地'].includes(relationType)) return '#2787A5'
  if (['causes', 'responds_to', '导致', '回应'].includes(relationType)) return '#C56A16'
  return '#7A8494'
}

function formatEdgeTooltip(edge = {}) {
  const source = escapeHtml(edge.sourceName || edge.source || '未知实体')
  const target = escapeHtml(edge.targetName || edge.target || '未知实体')
  const rawLabel = typeof edge.relationLabel === 'string'
    ? edge.relationLabel
    : typeof edge.label === 'string' ? edge.label : '关联'
  const label = escapeHtml(rawLabel)
  const header = `<div class="graph-edge-title"><strong>${source}</strong><span> → ${label} → </span><strong>${target}</strong></div>`

  if (RECORD_LINK_LABELS.has(rawLabel) && !edge.relationType) return header

  const numericConfidence = Number(edge.confidence)
  const confidence = Number.isFinite(numericConfidence)
    ? `${Math.round(Math.min(1, Math.max(0, numericConfidence)) * 100)}%`
    : '-'
  const evidenceCount = edge.evidenceCount === null || edge.evidenceCount === undefined
    ? '-'
    : `${escapeHtml(edge.evidenceCount)} 次`
  const evidence = edge.evidence ? escapeHtml(edge.evidence) : '暂无证据'
  const record = edge.recordId === null || edge.recordId === undefined
    ? '-'
    : `#${escapeHtml(edge.recordId)}`

  return `${header}
    <div class="graph-edge-meta"><span>置信度：${confidence}</span><span>证据次数：${evidenceCount}</span><span>来源记录：${record}</span></div>
    <div class="graph-edge-evidence"><span>关系证据</span><p>${evidence}</p></div>`
}

module.exports = { escapeHtml, relationshipColor, formatEdgeTooltip }
