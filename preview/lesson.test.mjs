import {test} from 'node:test'
import assert from 'node:assert/strict'
import {readFile} from 'node:fs/promises'
import {analyze,matches,slice,withSection,project} from './solver.mjs'
import {newLesson,diagnosis,diagnose,selectDepth,testPlane,canRecord,record,reassess,feedback,counterexample,reviewCounterexample} from './lesson.mjs'
const fixtures=JSON.parse(await readFile(new URL('./fixtures.json',import.meta.url)))
test('anchored A/B, committed plane, and remaining uncertainty are distinct decisions',()=>{
 const original=analyze(fixtures[0]);let lesson=newLesson()
 assert.equal(lesson.answer,null);assert.throws(()=>testPlane(lesson,1,original))
 lesson=diagnose(lesson,'one');assert.match(feedback(lesson.answer,original),/^Not quite/)
 lesson=testPlane(lesson,0,original);assert.equal(canRecord(lesson,original,0),false)
 lesson=selectDepth(lesson);assert.equal(canRecord(lesson,original,1),false)
 lesson=testPlane(lesson,1,original);assert.equal(canRecord(lesson,original,1),true)
 lesson=record(lesson,original,1)
 const measured=withSection(fixtures[0],slice(original.witnessB,1)),remaining=analyze(measured)
 assert.equal(matches(original.witnessA,measured),false);assert.equal(matches(original.witnessB,measured),true)
 assert.equal(original.witnessA.length,27);assert.equal(original.witnessB.length,26)
 assert.equal(diagnosis(remaining),'several');assert.equal(lesson.finalAnswer,null)
 assert.match(feedback(reassess(lesson,'one').finalAnswer,remaining),/^Not quite/)
 assert.match(feedback(reassess(lesson,'several').finalAnswer,remaining),/^Correct/)
})
test('one and no solution terminate diagnosis without fake measurements',()=>{
 for(const [fixture,expected]of [[fixtures[1],'one'],[fixtures[2],'none']]){
  const result=analyze(fixture),lesson=diagnose(newLesson(),expected)
  assert.equal(diagnosis(result),expected);assert.match(feedback(lesson.answer,result),/^Correct/)
  assert.equal(canRecord(lesson,result,0),false);assert.throws(()=>testPlane(lesson,0,result))
 }
})
test('C is withheld until the final decision, including an incorrect uniqueness answer',()=>{
 const drawing=fixtures[0],original=analyze(drawing)
 let lesson=newLesson()
 assert.equal(counterexample(lesson,drawing,original),null)
 assert.equal(reviewCounterexample(lesson,true).showingC,false)
 lesson=diagnose(lesson,'several')
 assert.equal(counterexample(lesson,drawing,original),null)
 lesson=testPlane(lesson,1,original)
 assert.equal(counterexample(lesson,drawing,original),null)
 lesson=record(lesson,original,1)
 const measured=withSection(drawing,slice(original.witnessB,1))
 assert.equal(counterexample(lesson,measured,original),null)
 for(const answer of ['one','several','none']){
  const completed=reassess(lesson,answer),proof=counterexample(completed,measured,original)
  assert.ok(proof);assert.equal(completed.showingC,true)
  assert.equal(feedback(answer,analyze(measured)).startsWith('Correct.'),answer==='several')
 }
})
test('generated C differs from anchored B and reproduces all views and retained sections',()=>{
 const drawing=fixtures[0],original=analyze(drawing),snapshot=structuredClone(original)
 let lesson=record(testPlane(diagnose(newLesson(),'several'),1,original),original,1)
 const measured=withSection(drawing,slice(original.witnessB,1))
 lesson=reassess(lesson,'one')
 const proof=counterexample(lesson,measured,original)
 assert.strictEqual(proof.b,original.witnessB)
 assert.equal(proof.b.length,26);assert.equal(proof.c.length,25)
 assert.equal(proof.differences.length,1)
 assert.equal(matches(proof.b,measured),true);assert.equal(matches(proof.c,measured),true)
 for(const view of ['FRONT','RIGHT','TOP'])assert.deepEqual(project(proof.b,view),project(proof.c,view))
 assert.ok(proof.differences.every(point=>measured.sections.every(s=>point[1]!==s.y)))
 assert.match(proof.caption,/B occupied; C empty/)
 assert.match(proof.measuredSummary,/Recorded Y=2: B 8 \/ C 8/)
 const review=reviewCounterexample(lesson,false)
 assert.equal(review.showingC,false)
 assert.deepEqual(counterexample(review,measured,original).c,proof.c)
 assert.equal(reviewCounterexample(review,true).showingC,true)
 assert.deepEqual(original,snapshot)
 assert.equal(original.witnessA.length,27)
})
test('C cannot be fabricated when the observations are unique, inconsistent, or reject B',()=>{
 const drawing=fixtures[0],original=analyze(drawing)
 const completed=reassess(record(testPlane(diagnose(newLesson(),'several'),1,original),original,1),'one')
 let allSections=drawing
 for(const y of [0,1,2])allSections=withSection(allSections,slice(original.witnessB,y))
 assert.equal(diagnosis(analyze(allSections)),'one')
 assert.equal(counterexample(completed,allSections,original),null)
 assert.equal(counterexample(completed,fixtures[2],original),null)
 const measured=withSection(drawing,slice(original.witnessB,1))
 assert.equal(counterexample(completed,measured,{...original,witnessB:original.witnessA}),null)
})
