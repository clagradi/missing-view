import {analyze,compareSection,matches,slice} from './solver.mjs'
export const diagnosis = evidence => !evidence.consistent ? 'none' : evidence.ambiguous ? 'several' : 'one'
export const newLesson = () => ({answer:null,testedDepth:null,recorded:false,finalAnswer:null,showingC:false})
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
export const reassess = (lesson,answer) => lesson.recorded&&lesson.finalAnswer===null ? {...lesson,finalAnswer:answer,showingC:true} : lesson
export const reviewCounterexample = (lesson,show) => lesson.recorded&&lesson.finalAnswer!==null ? {...lesson,showingC:show} : lesson
const pointKey = point => point.join(',')
export function counterexample(lesson,drawing,original) {
  if(!lesson.recorded||lesson.finalAnswer===null||!original.witnessB)return null
  const b=original.witnessB,remaining=analyze(drawing),bKeys=new Set(b.map(pointKey))
  if(!remaining.consistent||!matches(b,drawing))return null
  const c=[remaining.witnessA,remaining.witnessB].find(points=>points&&
    (points.length!==b.length||points.some(p=>!bKeys.has(pointKey(p))))&&matches(points,drawing))
  if(!c)return null
  const cKeys=new Set(c.map(pointKey))
  const differences=[...b.filter(p=>!cKeys.has(pointKey(p))),...c.filter(p=>!bKeys.has(pointKey(p)))].sort((a,b)=>a[1]-b[1]||a[0]-b[0]||a[2]-b[2])
  const focus=differences[0],where=`X=${focus[0]+1}, Y=${focus[1]+1}, Z=${focus[2]+1}`
  return {b,c,differences,focus,
    caption:`Highlighted (${where}): B ${bKeys.has(pointKey(focus))?'occupied':'empty'}; C ${cKeys.has(pointKey(focus))?'occupied':'empty'}. Outside the recorded sections.`,
    measuredSummary:[...(drawing.sections??[])].sort((a,b)=>a.y-b.y).map(s=>`Recorded Y=${s.y+1}: B ${slice(b,s.y).occupied.length} / C ${slice(c,s.y).occupied.length}`).join(' · ')}
}
export const verdictText = evidence => ({one:'One shape satisfies every observation.',several:'Several shapes satisfy every observation.',none:'No shape can satisfy every observation.'})[diagnosis(evidence)]
export const feedback = (answer,evidence) => `${answer===diagnosis(evidence)?'Correct.':'Not quite.'} ${verdictText(evidence)}`
