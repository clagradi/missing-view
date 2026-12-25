export const views = ['FRONT', 'RIGHT', 'TOP']
const key = p => p.join(',')
export const cell = ([x, y, z], view) => view === 'FRONT' ? [x, y] : view === 'RIGHT' ? [z, y] : [x, z]
export const project = (points, view) => new Set(points.map(p => key(cell(p, view))))
const equal = (a, b) => a.size === b.size && [...a].every(x => b.has(x))
const sections = drawing => drawing.sections ?? (drawing.section ? [drawing.section] : [])
export const slice = (points,y) => ({y,occupied:points.filter(p=>p[1]===y).map(([x,,z])=>[x,z])})
export const withSection = (drawing,observation) => ({...drawing,sections:[...sections(drawing).filter(s=>s.y!==observation.y),observation].sort((a,b)=>a.y-b.y)})
export const compareSection = (result,y) => {const a=slice(result.witnessA,y).occupied,b=result.witnessB&&slice(result.witnessB,y).occupied;return {a,b,distinguishesWitnesses:!!b&&!equal(new Set(a.map(key)),new Set(b.map(key)))}}
export function matches(points, drawing) {
  return Object.entries(drawing.views).every(([view, cells]) => equal(project(points, view), new Set(cells.map(key)))) &&
    sections(drawing).every(s => equal(new Set(points.filter(p => p[1] === s.y).map(([x, , z]) => key([x, z]))), new Set(s.occupied.map(key))))
}
export function analyze(drawing) {
  const allowed = Object.fromEntries(Object.entries(drawing.views).map(([view, cells]) => [view, new Set(cells.map(key))]))
  const measured = sections(drawing).map(s=>({...s,marked:new Set(s.occupied.map(key))}))
  const hull = []
  for (let x = 0; x < drawing.size; x++) for (let y = 0; y < drawing.size; y++) for (let z = 0; z < drawing.size; z++) {
    const p = [x, y, z]
    if (Object.entries(allowed).every(([view, cells]) => cells.has(key(cell(p, view)))) && measured.every(s=>y!==s.y||s.marked.has(key([x,z])))) hull.push(p)
  }
  const conflicts = []
  for (const [view, cells] of Object.entries(drawing.views)) {
    const actual = project(hull, view)
    for (const c of [...cells].sort((a, b) => a[1] - b[1] || a[0] - b[0])) if (!actual.has(key(c))) conflicts.push({view, cell: c})
  }
  for (const s of measured) for (const c of s.occupied) if (!hull.some(p => key(p) === key([c[0], s.y, c[1]]))) conflicts.push({view:'TOP',cell:c})
  if (conflicts.length) return {hull, forced: [], witnessA: [], witnessB: null, conflicts, consistent: false, ambiguous: false, suggestedSection: null}
  const forced = hull.filter(p => !matches(hull.filter(q => key(p) !== key(q)), drawing))
  const mandatory = new Set(forced.map(key))
  const score = p => p.reduce((n, c) => n + Math.abs(c * 2 - drawing.size + 1), 0)
  const candidate = hull.filter(p => !mandatory.has(key(p))).sort((a, b) => score(a) - score(b) || a[1] - b[1] || a[0] - b[0] || a[2] - b[2])[0]
  return {hull, forced, witnessA: hull, witnessB: candidate ? hull.filter(p => key(p) !== key(candidate)) : null, conflicts, consistent: true, ambiguous: !!candidate, suggestedSection: candidate?.[1] ?? null}
}
