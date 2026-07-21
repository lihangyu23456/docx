const test = require('node:test')
const assert = require('node:assert/strict')
const {
  escapeHtml,
  relationshipColor,
  formatEdgeTooltip
} = require('../../src/utils/graphRelation.cjs')

test('formats detailed entity relationship tooltip with escaped evidence', () => {
  const html = formatEdgeTooltip({
    sourceName: '<林海峰>',
    targetName: '华东监测中心',
    label: '归属',
    relationType: 'belongs_to',
    confidence: 0.91,
    evidenceCount: 3,
    evidence: '林海峰 <代表> 华东监测中心',
    recordId: 27
  })

  assert.match(html, /&lt;林海峰&gt;/)
  assert.match(html, /华东监测中心/)
  assert.match(html, /归属/)
  assert.match(html, /91%/)
  assert.match(html, /3 次/)
  assert.match(html, /林海峰 &lt;代表&gt; 华东监测中心/)
  assert.match(html, /#27/)
})

test('keeps entity-record tooltip compact without invented details', () => {
  const html = formatEdgeTooltip({
    sourceName: '林海峰',
    targetName: '供应链风险监测平台发布',
    label: '涉及'
  })

  assert.match(html, /林海峰/)
  assert.match(html, /供应链风险监测平台发布/)
  assert.match(html, /涉及/)
  assert.doesNotMatch(html, /置信度/)
  assert.doesNotMatch(html, /证据次数/)
})

test('uses preserved relationLabel when ECharts replaces label with config', () => {
  const html = formatEdgeTooltip({
    sourceName: '天阙系统',
    targetName: 'MySQL',
    relationLabel: '关联',
    label: { show: false },
    relationType: 'related_to',
    confidence: 0.95,
    evidenceCount: 2,
    evidence: '系统使用 MySQL 作为主数据库',
    recordId: 30
  })

  assert.match(html, /→ 关联 →/)
  assert.doesNotMatch(html, /\[object Object\]/)
})

test('uses placeholders for missing entity relationship details', () => {
  const html = formatEdgeTooltip({ sourceName: 'A', targetName: 'B', label: '关联' })
  assert.match(html, /置信度：-/)
  assert.match(html, /证据次数：-/)
  assert.match(html, /暂无证据/)
})

test('escapes html and assigns stable colors by relationship family', () => {
  assert.equal(escapeHtml('&<>"\''), '&amp;&lt;&gt;&quot;&#39;')
  assert.notEqual(relationshipColor('opposes'), relationshipColor('belongs_to'))
  assert.equal(relationshipColor('发生地'), relationshipColor('located_in'))
})
