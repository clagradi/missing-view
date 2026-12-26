import {compareSection} from './solver.mjs'
export const diagnosis = evidence => !evidence.consistent ? 'none' : evidence.ambiguous ? 'several' : 'one'
export const newLesson = () => ({answer:null,testedDepth:null,recorded:false,finalAnswer:null})
export const diagnose = (lesson,answer) => lesson.answer===null ? {...lesson,answer} : lesson
export const selectDepth = lesson => ({...lesson,testedDepth:null})
export function testPlane(lesson,depth,original) {
  if(lesson.answer===null||!original.ambiguous||lesson.recorded) throw Error('Diagnose before testing an unrecorded pair')
  return {...lesson,testedDepth:depth}
}
export const canRecord = (lesson,original,depth) => lesson.answer!==null&&!lesson.recorded&&lesson.testedDepth===depth&&original.ambiguous&&compareSection(original,depth).distinguishesWitnesses
export function record(lesson,original,depth) {
  if(!canRecord(lesson,original,depth)) throw Error('Test a distinguishing plane before recording')
  return {...lesson,recorded:true}
}
export const reassess = (lesson,answer) => lesson.recorded&&lesson.finalAnswer===null ? {...lesson,finalAnswer:answer} : lesson
export const verdictText = evidence => ({one:'One shape satisfies every observation.',several:'Several shapes satisfy every observation.',none:'No shape can satisfy every observation.'})[diagnosis(evidence)]
export const feedback = (answer,evidence) => `${answer===diagnosis(evidence)?'Correct.':'Not quite.'} ${verdictText(evidence)}`
