import {test} from 'node:test'
import assert from 'node:assert/strict'
import {readFile} from 'node:fs/promises'
import {analyze,matches,slice,withSection} from './solver.mjs'
import {newLesson,diagnosis,diagnose,selectDepth,testPlane,canRecord,record,reassess,feedback} from './lesson.mjs'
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
