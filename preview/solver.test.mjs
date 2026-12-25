import test from 'node:test'
import assert from 'node:assert/strict'
import {readFileSync} from 'node:fs'
import {analyze, matches, project, views, slice, withSection, compareSection} from './solver.mjs'
const fixtures = JSON.parse(readFileSync(new URL('./fixtures.json', import.meta.url)))
for (const fixture of fixtures) test(`JavaScript preview agrees with Kotlin fixture ${fixture.id}`, () => {
  assert.deepEqual(analyze(fixture), fixture.expected)
})
test('all 256 two-by-two-by-two grids are classified against independently enumerated solutions', () => {
  const voxels = []
  for (let x=0;x<2;x++) for(let y=0;y<2;y++) for(let z=0;z<2;z++) voxels.push([x,y,z])
  const grids = Array.from({length:256},(_,mask)=>voxels.filter((_,i)=>mask & (1<<i)))
  for(const grid of grids) {
    const drawing={size:2,views:Object.fromEntries(views.map(view=>[view,[...project(grid,view)].map(s=>s.split(',').map(Number))]))}
    const solutions=grids.filter(g=>matches(g,drawing))
    const result=analyze(drawing)
    assert.equal(result.ambiguous,solutions.length>1)
    assert.ok(matches(result.witnessA,drawing))
    if(result.witnessB) assert.ok(matches(result.witnessB,drawing))
    const forced=voxels.filter(v=>solutions.every(s=>s.some(p=>p.join(',')===v.join(','))))
    assert.deepEqual(result.forced,forced)
  }
})

test('measurement choice distinguishes the middle but retains both witnesses after an outer observation',()=>{
 const d=fixtures[0],e=analyze(d),specimen=e.witnessB
 assert.equal(compareSection(e,0).distinguishesWitnesses,false)
 assert.equal(compareSection(e,2).distinguishesWitnesses,false)
 assert.equal(compareSection(e,1).distinguishesWitnesses,true)
 const lower=withSection(d,slice(specimen,0)),a=analyze(lower)
 assert.equal(a.forced.length,9);assert.equal(a.ambiguous,true)
 assert.equal(matches(e.witnessA,lower),true);assert.equal(matches(e.witnessB,lower),true)
 const middle=withSection(lower,slice(specimen,1)),b=analyze(middle)
 assert.equal(b.forced.length,17);assert.equal(b.ambiguous,true)
 const complete=withSection(middle,slice(specimen,2)),c=analyze(complete)
 assert.equal(c.forced.length,26);assert.equal(c.ambiguous,false)
})
