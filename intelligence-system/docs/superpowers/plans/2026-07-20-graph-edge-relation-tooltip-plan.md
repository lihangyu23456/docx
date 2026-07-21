# Knowledge Graph Edge Relation Tooltip Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Expose complete entity-relation metadata on graph edges and show a safe, detailed ECharts tooltip when users hover a relationship line.

**Architecture:** Extend the existing graph edge DTO and populate it directly from `EntityRelation`. Keep tooltip formatting and relationship color selection in a small CommonJS utility that can be tested with Node's built-in test runner and consumed by `GraphView.vue`.

**Tech Stack:** Spring Boot 3.2, Java 17, JUnit 5, Mockito, Vue 3, ECharts 5, Node built-in test runner.

## Global Constraints

- Do not change relation extraction, database schema, node click behavior, or graph size limits.
- Entity-to-record edges must not invent confidence, evidence, evidence count, or source record data.
- Tooltip evidence must be HTML escaped.
- Edge labels remain hidden until hover so dense graphs stay readable.
- Git commit steps are omitted because `intelligence-system` is untracked in the parent repository.

---

### Task 1: Complete graph edge API data

**Files:**
- Modify: `backend/src/main/java/com/neu/intelligence/dto/GraphEdgeDTO.java`
- Modify: `backend/src/main/java/com/neu/intelligence/service/impl/GraphServiceImpl.java`
- Create: `backend/src/test/java/com/neu/intelligence/service/impl/GraphServiceImplTest.java`

**Interfaces:**
- Produces: `GraphEdgeDTO` getters/setters for `sourceName`, `targetName`, `relationType`, `confidence`, `evidence`, `evidenceCount`, and `recordId`.
- Produces: entity relation graph edges populated from `EntityRelation`; entity-record edges retain null detail fields.

- [ ] **Step 1: Write a failing entity-edge metadata test**

Create a JUnit test with two `Entity` values and one `EntityRelation`, then assert the returned edge has source/target display names, `belongs_to`, `归属`, confidence `0.91`, evidence text, count `3`, and record ID `27`.

- [ ] **Step 2: Run the focused test and verify RED**

Run:

```powershell
mvn -Dtest=GraphServiceImplTest test
```

Expected: compilation failure because the new `GraphEdgeDTO` accessors do not exist.

- [ ] **Step 3: Add DTO properties and populate entity-relation edges**

Add the seven properties with JavaBean accessors. Replace the generic entity-relation `addEdge` call with an overload accepting both `Entity` objects and `EntityRelation`, mapping all stored fields without defaults.

- [ ] **Step 4: Add and verify entity-record null metadata behavior**

Extend the test fixture with one record link and assert its `label` is `涉及` while confidence, evidence, evidence count, and relation source record ID remain null.

- [ ] **Step 5: Run backend tests and verify GREEN**

Run:

```powershell
mvn test
```

Expected: all tests pass with zero failures and zero errors.

---

### Task 2: Safe detailed edge tooltip and relationship highlighting

**Files:**
- Create: `frontend/src/utils/graphRelation.cjs`
- Create: `frontend/tests/unit/graphRelation.test.cjs`
- Modify: `frontend/src/views/intelligence/GraphView.vue`
- Modify: `frontend/package.json`

**Interfaces:**
- Produces: `escapeHtml(value): string`.
- Produces: `relationshipColor(relationType): string`.
- Produces: `formatEdgeTooltip(edge): string`.
- Consumes: complete graph edge fields from Task 1.

- [ ] **Step 1: Write failing tooltip utility tests**

Use `node:test` and `node:assert/strict` to assert:

- A detailed `belongs_to` edge contains escaped entity names, `归属`, `91%`, `3 次`, escaped evidence, and `#27`.
- A record edge omits confidence/evidence rows.
- Missing detail fields render `-` and `暂无证据` for an entity relationship.
- `relationshipColor('opposes')` and `relationshipColor('belongs_to')` return different stable colors.

- [ ] **Step 2: Run utility tests and verify RED**

Run:

```powershell
node --test tests/unit/graphRelation.test.cjs
```

Expected: failure because `src/utils/graphRelation.cjs` does not exist.

- [ ] **Step 3: Implement the minimal pure utility**

Implement HTML escaping for `& < > " '`, clamp numeric confidence to `0..1`, format detailed entity relations, keep record links compact, and map relation categories to red, teal, cyan, orange, or neutral gray.

- [ ] **Step 4: Run utility tests and verify GREEN**

Run:

```powershell
node --test tests/unit/graphRelation.test.cjs
```

Expected: all four tests pass.

- [ ] **Step 5: Integrate full edge data into ECharts**

Require the utility in `GraphView.vue`. Preserve every backend edge field, resolve display names from nodes as fallback, use `formatEdgeTooltip` for edge tooltips, apply relationship colors, add per-edge emphasis width/opacity, and keep default edge labels hidden.

- [ ] **Step 6: Build and run all frontend checks**

Run:

```powershell
npm run test:unit
npm run build
```

Expected: unit tests pass and production build exits 0. Existing bundle-size warnings are allowed.

- [ ] **Step 7: Browser acceptance test**

Open `http://localhost:8080/graph` with Playwright, snapshot after the force layout settles, hover a real entity-relation edge, and verify the tooltip contains both entity names, Chinese relationship label, confidence, evidence count, evidence, and source record. Confirm zero console errors and verify clicking a record node still opens its detail dialog.

---

### Task 3: Final regression verification

**Files:**
- Verify only; no production changes expected.

**Interfaces:**
- Consumes: backend edge API and frontend tooltip behavior from Tasks 1-2.

- [ ] **Step 1: Verify live graph API**

Call `GET /intelligence/api/intelligence/graph` and confirm at least one entity edge returns the complete metadata fields while record links contain null detail fields.

- [ ] **Step 2: Run complete builds**

Run `mvn test` and `npm run test:unit && npm run build` from their respective directories. Confirm exit code 0 and no test failures.

- [ ] **Step 3: Confirm services remain healthy**

Confirm both `http://localhost:8088/intelligence/api/intelligence/graph` and `http://localhost:8080/` return HTTP 200.
