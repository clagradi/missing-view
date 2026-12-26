import * as THREE from 'three'
import {OrbitControls} from './vendor/OrbitControls.js'
import {analyze, cell, matches, slice, withSection, compareSection} from './solver.mjs'
import {newLesson, diagnosis, diagnose, selectDepth, testPlane, canRecord, record, reassess, verdictText, feedback, counterexample, reviewCounterexample} from './lesson.mjs'

const fixtures = await fetch('./fixtures.json').then(r => {if(!r.ok)throw Error('Missing Kotlin fixtures');return r.json()})
const viewport=document.querySelector('#viewport')
const renderer=new THREE.WebGLRenderer({antialias:true,alpha:true})
renderer.setPixelRatio(Math.min(window.devicePixelRatio,2))
renderer.shadowMap.enabled=true
renderer.shadowMap.type=THREE.PCFShadowMap
renderer.outputColorSpace=THREE.SRGBColorSpace
renderer.toneMapping=THREE.ACESFilmicToneMapping
renderer.toneMappingExposure=.9
renderer.setClearColor(0xe9ede7,0)
viewport.prepend(renderer.domElement)
const scene=new THREE.Scene()
scene.background=new THREE.Color(0xe9ede7)
const camera=new THREE.PerspectiveCamera(32,1,0.05,50)
camera.position.set(1.1,1.8,3.2)
const orbit=new OrbitControls(camera,renderer.domElement)
orbit.target.set(0,.35,0)
orbit.enableDamping=true
orbit.minDistance=2.2
orbit.maxDistance=8
orbit.maxPolarAngle=Math.PI*.48
orbit.minPolarAngle=Math.PI*.06
const hemi=new THREE.HemisphereLight(0xffffff,0x718c81,2.7)
scene.add(hemi)
const keyLight=new THREE.DirectionalLight(0xfff6df,3.3)
keyLight.position.set(-2,5,3)
keyLight.castShadow=true
keyLight.shadow.mapSize.set(2048,2048)
keyLight.shadow.camera.left=-3
keyLight.shadow.camera.right=3
keyLight.shadow.camera.top=3
keyLight.shadow.camera.bottom=-3
keyLight.shadow.bias=-.0002
scene.add(keyLight)
const fillLight=new THREE.DirectionalLight(0xbde1d6,1.3)
fillLight.position.set(3,1,-2)
scene.add(fillLight)
const ground=new THREE.Mesh(new THREE.PlaneGeometry(200,200),new THREE.MeshStandardMaterial({color:0xe9ede7,roughness:1}))
ground.rotation.x=-Math.PI/2
ground.position.y=-.018
ground.receiveShadow=true
scene.add(ground)
const content=new THREE.Group()
scene.add(content)
const cubeGeometry=new THREE.BoxGeometry(.185,.185,.185)
const edgeGeometry=new THREE.EdgesGeometry(cubeGeometry)
const amberMaterial=new THREE.MeshStandardMaterial({color:0xcf9d5a,roughness:.5,metalness:.1})
const tealMaterial=new THREE.MeshStandardMaterial({color:0x5d9c8b,roughness:.5,metalness:.08})
const edgeMaterial=new THREE.LineBasicMaterial({color:0xf7eed4,transparent:true,opacity:.32})
const state={index:0,cut:false,exploded:false,depth:0,observations:[],practice:true,lesson:newLesson(),ray:null}
const specimen=analyze(fixtures[0]).witnessB
const depthName=y=>['Lower','Middle','Upper'][y]
const plateGeometry=new THREE.CylinderGeometry(.56,.56,.018,80)
const plateMaterial=new THREE.MeshStandardMaterial({color:0xd9e1d3,roughness:.9})
const probeMaterial=new THREE.MeshStandardMaterial({color:0x54b8a2,roughness:.3,metalness:.25})
const probeGeometry=new THREE.SphereGeometry(.055,24,16)
const probe=new THREE.Mesh(probeGeometry,probeMaterial)
probe.position.set(0,.12,.48)
scene.add(probe)
const railGeometry=new THREE.CylinderGeometry(.009,.009,.4,16)
const railMaterial=new THREE.MeshStandardMaterial({color:0x6a8c82,metalness:.25,roughness:.6})
const rail=new THREE.Mesh(railGeometry,railMaterial)
rail.position.set(0,.32,.48);scene.add(rail)
// Every render generation shares these resources; removing an object does not allocate GPU buffers.
const frameBox=new THREE.BoxGeometry(.68,.008,.68)
const frameGeometry=new THREE.EdgesGeometry(frameBox)
frameBox.dispose()
const frameMaterial=new THREE.LineBasicMaterial({color:0x4aa78e})
const comparisonFrameMaterial=new THREE.LineBasicMaterial({color:0xd9a23c})
const differenceMaterial=new THREE.LineBasicMaterial({color:0xd9a23c})
const rayGeometry=new THREE.BoxGeometry(1,1,1)
const rayMaterial=new THREE.MeshBasicMaterial({color:0xf4bf49,transparent:true,opacity:.38,depthWrite:false})
const hitMaterial=new THREE.MeshStandardMaterial({color:0xf2bd48,roughness:.5})
const rejectedMaterial=new THREE.MeshStandardMaterial({color:0xc67866,roughness:.8,transparent:true,opacity:.3,depthWrite:false})
let needsRender=true
orbit.addEventListener('change',()=>{needsRender=true})
const planes=[]
let movingProbe=null
const raycaster=new THREE.Raycaster()
const pointer=new THREE.Vector2()
function moveProbe(fraction){
 needsRender=true
 probe.position.y=.12+fraction*.2
 for(const frame of planes)frame.position.y=.12+fraction*(state.exploded?.275:.2)
}
function endProbe(){
 movingProbe=null;orbit.enabled=true;moveProbe(state.depth)
}
function chooseDepth(depth){
 if(state.depth!==depth){state.depth=depth;state.lesson=selectDepth(state.lesson)}
 state.cut=!state.practice||(state.lesson.recorded&&state.lesson.finalAnswer!==null)
}
renderer.domElement.addEventListener('pointerdown',event=>{
 if(state.practice&&(!state.lesson.answer||(state.lesson.recorded&&state.lesson.finalAnswer===null)))return
 const rect=renderer.domElement.getBoundingClientRect()
 pointer.set((event.clientX-rect.left)/rect.width*2-1,-(event.clientY-rect.top)/rect.height*2+1)
 raycaster.setFromCamera(pointer,camera)
 if(raycaster.intersectObject(probe).length){
  event.stopImmediatePropagation();orbit.enabled=false
  movingProbe={y:event.clientY,depth:state.depth}
  renderer.domElement.setPointerCapture(event.pointerId)
  if(!state.practice)state.cut=true
  renderState()
 }
},true)
renderer.domElement.addEventListener('pointermove',event=>{
 if(!movingProbe)return
 event.stopImmediatePropagation()
 const fraction=Math.max(0,Math.min(2,movingProbe.depth+(movingProbe.y-event.clientY)/renderer.domElement.clientHeight*8))
 const index=Math.round(fraction)
 if(index!==state.depth){chooseDepth(index);renderState()}
 moveProbe(fraction)
},true)
renderer.domElement.addEventListener('pointerup',event=>{
 if(!movingProbe)return
 event.stopImmediatePropagation();endProbe()
},true)
for(const type of ['pointercancel','lostpointercapture'])renderer.domElement.addEventListener(type,endProbe,true)
window.addEventListener('blur',endProbe)
const $=selector=>document.querySelector(selector)
const rayContains=(point,ray)=>{const c=cell(point,ray.view);return c[0]===ray.cell[0]&&c[1]===ray.cell[1]}
function renderState(){
  while(content.children.length)content.remove(content.children[0])
  const original=analyze(fixtures[state.index])
  const drawing={...fixtures[state.index],sections:state.observations}
  const result=analyze(drawing)
  const blind=state.practice&&state.lesson.answer===null
  const anchored=state.practice
  const proof=state.practice?counterexample(state.lesson,drawing,original):null
  const showingC=proof!==null&&state.lesson.showingC
  const display=showingC?{...original,witnessA:proof.c,witnessB:proof.b}:anchored?original:result
  const differences=new Set((showingC?proof.differences:[]).map(p=>p.join(',')))
  const planning=state.practice&&state.lesson.answer!==null&&original.ambiguous&&!state.lesson.recorded
  const reassessing=state.practice&&state.lesson.recorded&&state.lesson.finalAnswer===null
  const tested=state.lesson.testedDepth===state.depth
  const recorded=state.observations.some(s=>s.y===state.depth)
  const comparison=display.consistent?compareSection(display,state.depth):null
  const forced=new Set((anchored&&!showingC?[]:result.forced).map(v=>v.join(',')))
  const spacing=state.exploded?.275:.2
  const rejectedA=anchored&&!showingC&&state.lesson.recorded&&!matches(original.witnessA,drawing)
  planes.length=0;probe.visible=!blind;rail.visible=!blind
  function addModel(points,offset,rejected=false){
    const group=new THREE.Group();group.position.set(offset,0,.04)
    for(const point of points){
      if(state.cut&&point[1]!==state.depth)continue
      const hit=differences.has(point.join(','))||(state.ray&&rayContains(point,state.ray))
      const material=rejected?rejectedMaterial:hit?hitMaterial:forced.has(point.join(','))?tealMaterial:amberMaterial
      const mesh=new THREE.Mesh(cubeGeometry,material)
      mesh.position.set((point[0]-1)*spacing,point[1]*spacing+.12,(point[2]-1)*spacing)
      mesh.castShadow=!rejected;mesh.receiveShadow=true
      mesh.add(new THREE.LineSegments(edgeGeometry,edgeMaterial));group.add(mesh)
    }
    if(showingC){
      const occupied=new Set(points.map(p=>p.join(',')))
      for(const point of proof.differences){
        if(occupied.has(point.join(','))||(state.cut&&point[1]!==state.depth))continue
        const ghost=new THREE.LineSegments(edgeGeometry,differenceMaterial)
        ghost.position.set((point[0]-1)*spacing,point[1]*spacing+.12,(point[2]-1)*spacing)
        ghost.scale.setScalar(1.04);group.add(ghost)
      }
    }
    if(state.ray){
      const {view,cell:[u,v]}=state.ray
      const beam=new THREE.Mesh(rayGeometry,rayMaterial)
      const length=spacing*2+.28
      if(view==='FRONT'){beam.position.set((u-1)*spacing,v*spacing+.12,0);beam.scale.set(.018,.018,length)}
      if(view==='RIGHT'){beam.position.set(0,v*spacing+.12,(u-1)*spacing);beam.scale.set(length,.018,.018)}
      if(view==='TOP'){beam.position.set((u-1)*spacing,spacing+.12,(v-1)*spacing);beam.scale.set(.018,length,.018)}
      group.add(beam)
    }
    if(proof)for(const observation of state.observations){
      const retained=new THREE.LineSegments(frameGeometry,frameMaterial)
      retained.position.set(offset,.12+observation.y*spacing,.04)
      const scale=state.exploded?1.31:1.05;retained.scale.set(scale,1,scale);content.add(retained)
    }
    const frame=new THREE.LineSegments(frameGeometry,proof?comparisonFrameMaterial:frameMaterial)
    frame.position.set(offset,.12+state.depth*spacing,.04)
    if(state.exploded)frame.scale.set(1.25,1,1.25)
    content.add(frame);planes.push(frame)
    const plate=new THREE.Mesh(plateGeometry,plateMaterial);plate.receiveShadow=true;group.add(plate);content.add(group)
  }
  if(!blind){addModel(display.consistent?display.witnessA:display.hull,-.76,rejectedA);addModel(display.witnessB??(display.consistent?display.witnessA:[]),.76)}
  for(const [view,id]of[['FRONT','front'],['RIGHT','right'],['TOP','top']]){
    const grid=document.getElementById(id),marked=new Set(drawing.views[view].map(p=>p.join(',')))
    grid.replaceChildren()
    for(let v=2;v>=0;v--)for(let u=0;u<3;u++){
      const c=document.createElement(blind?'span':'button')
      const conflict=!blind&&result.conflicts.some(x=>x.view===view&&x.cell[0]===u&&x.cell[1]===v)
      const selected=state.ray?.view===view&&state.ray.cell[0]===u&&state.ray.cell[1]===v
      c.className='cell'+(marked.has(`${u},${v}`)?' marked':'')+(conflict?' conflict':'')+(selected?' selected':'')
      c.setAttribute('aria-label',`${view.toLowerCase()} cell ${u+1}, ${v+1}: ${marked.has(`${u},${v}`)?'marked':'empty'}${!blind?'; show its ray':''}`)
      if(!blind){c.setAttribute('aria-pressed',String(selected));c.addEventListener('click',()=>{state.ray={view,cell:[u,v]};renderState();document.querySelector(`#${id} [aria-pressed="true"]`)?.focus()})}
      grid.append(c)
    }
  }
  $('#practice').setAttribute('aria-pressed',String(state.practice));$('#explore').setAttribute('aria-pressed',String(!state.practice))
  document.querySelectorAll('button[data-case]').forEach(b=>{b.setAttribute('aria-pressed',String(Number(b.dataset.case)===state.index));b.childNodes[1].textContent=state.practice?` Case 0${Number(b.dataset.case)+1} `:` ${['The hidden centre','Every cell determined','One impossible mark'][Number(b.dataset.case)]} `})
  $('h1').innerHTML=blind?'What can these <br><em>views prove?</em>':!result.consistent?'One mark has <br><em>no source.</em>':result.ambiguous?'More than one <br><em>shape can fit.</em>':'One shape. <br><em>Every cell required.</em>'
  // Reassessment is a new decision: do not reveal its verdict in copy or accessibility.
  if(reassessing)$('h1').innerHTML='One hypothesis <br><em>was rejected.</em>'
  $('.lede').textContent=blind?'Read the three silhouettes. Decide what they establish before revealing the objects.':reassessing?'A failed the measurement. B survives. Is that enough to prove the whole shape?':'Tap a cell in any view to trace its ray through the objects. A marked ray needs at least one occupied cell.'
  $('.shape-label.a').hidden=blind;$('.shape-label.b').hidden=blind
  $('#label-a').textContent=showingC?'C':anchored?'A':result.consistent?'MAX':'HULL';$('#label-b').textContent=anchored?'B':result.witnessB?'ALT':result.consistent?'SAME':'NONE'
  $('#count-a').textContent=blind?'':showingC?`${proof.c.length} cells · valid`:anchored?`${original.witnessA.length} cells${rejectedA?' · rejected':''}`:result.consistent?`${result.witnessA.length} cells · current maximum`:'Permitted volume; not a solution'
  $('#count-b').textContent=blind?'':anchored?(original.witnessB?`${original.witnessB.length} cells${showingC?' · valid original B':state.lesson.recorded?' · survives':''}`:original.consistent?'Same unique shape':'No valid shape'):result.witnessB?`${result.witnessB.length} cells · current alternative`:result.consistent?'Same unique shape':'No valid shape'
  if(!blind&&!original.consistent&&anchored)$('#count-a').textContent='Permitted volume; not a solution'
  const status=$('#status')
  status.textContent=blind?'YOUR TURN · 1 / 3':reassessing?'YOUR TURN · 3 / 3':planning?'CHOOSE EVIDENCE · 2 / 3':diagnosis(result).toUpperCase()
  status.className='status '+(!result.consistent&&!blind?'coral':'teal')
  $('#finding-title').textContent=blind?'How many shapes fit?':reassessing?'Does one surviving example prove uniqueness?':planning?'Which plane can distinguish A and B?':verdictText(result)
  $('#finding-text').textContent=blind?'A marked cell needs at least one occupied voxel on its ray. An empty cell excludes its entire ray.':reassessing?'The fixed reference measurement rejected original A and retained original B. Decide whether other shapes might still fit.':planning?feedback(state.lesson.answer,original):state.practice?(state.lesson.recorded?feedback(state.lesson.finalAnswer,result):feedback(state.lesson.answer,original)):!result.consistent?'The coral front mark needs a voxel at height 2, but the right view excludes that entire row.':!result.witnessB?'The right display repeats the same unique shape. Every occupied cell is required.':state.observations.length?'Current maximum and alternative are recomputed from all retained observations. They are new examples, not the original A/B.':'These are two examples of shapes that reproduce every silhouette.'
  $('#answers').hidden=!(blind||reassessing)
  $('#answers').setAttribute('aria-label',reassessing?'Your conclusion after measurement':'Your diagnosis')
  $('#test-plane').hidden=!planning
  $('#test-plane').textContent=tested?'Test this plane again':'Test this plane'
  $('#lesson-note').textContent=blind?'':reassessing?'The original A/B labels keep their identities.':planning?(tested?comparison.distinguishesWitnesses?'Different sections. This measurement can reject one of the original pair. Record the reference section to see which.':'Same section. Both original hypotheses survive this test. Choose another plane.':'A and B are anchored examples. Inspect their separated cells, choose a plane, then test it. The cut is hidden until you commit.'):proof?(showingC?'B and C are different, yet both fit all views and every recorded section. Review A to revisit the rejected example.':'Original A is rejected; original B survives. Show C to compare two valid shapes without changing mode.'):'Choose another case or explore freely.'
  $('#counterexample-toggle').hidden=proof===null
  $('#counterexample-toggle').textContent=showingC?'Review rejected A':'Show valid C'
  $('#counterexample-toggle').setAttribute('aria-pressed',String(showingC))
  $('#counterexample-caption').hidden=proof===null
  $('#counterexample-caption').textContent=proof?(showingC?`${proof.caption} ${proof.measuredSummary}. Teal: recorded section · Gold: current comparison.`:'Original A is rejected by the measured Middle section. Original B keeps its identity.'):''
  $('#proof').textContent=blind?'Read the marked and empty cells.':reassessing?'A rejected · B survives.':result.consistent?(result.ambiguous?'Several shapes reproduce every observation.':'The unique shape reproduces every observation.'):'No complete shape explains front cell (1, 2).'
  $('#forced-count').textContent=blind||reassessing?'':result.consistent?`${result.forced.length} required · ${result.hull.length-result.forced.length} optional`:'No solution; required/optional counts do not apply.'
  $('.observation-picker').hidden=blind||(!original.ambiguous&&state.practice)
  $('.controls').hidden=blind
  $('.observation-picker label').firstChild.textContent=proof?'Compare a section ':'Choose a measurement '
  $('#depth').disabled=state.practice&&state.lesson.recorded&&proof===null
  $('#depth').value=state.depth;$('#depth-name').textContent=`${depthName(state.depth)} plane${recorded?' · recorded':''}`
  $('#section').hidden=state.practice&&proof===null
  $('#record').hidden=state.practice&&!planning
  $('#record').disabled=state.practice?!canRecord(state.lesson,original,state.depth):state.index!==0||!state.cut
  $('#record').firstChild.textContent=recorded?'Erase observation ':'Record specimen section '
  $('#record').setAttribute('aria-pressed',String(recorded));$('#section').setAttribute('aria-pressed',String(state.cut));$('#explode').setAttribute('aria-pressed',String(state.exploded))
  $('#section').lastChild.textContent=state.cut?' Whole objects':' Open section'
  $('#comparison').textContent=planning&&!tested?'Section hidden. Moving the probe chooses a plane; testing reveals it.':!display.consistent?'An impossible drawing has no valid pair to compare.':!display.witnessB?'Every occupied cell is determined.':showingC?`C shows ${comparison.a.length} cells; original B shows ${comparison.b.length}. ${recorded?'Recorded section: they agree.':comparison.distinguishesWitnesses?'Different here, outside the recorded section.':'Same section here.'}`:`The ${anchored?'original':'current'} pair shows ${comparison.a.length} versus ${comparison.b.length} cells. ${comparison.distinguishesWitnesses?'Different sections.':'Same section.'}`
  $('#scene-mode').textContent=blind?'READ THE THREE VIEWS':showingC?`VALID C / ORIGINAL B · ${state.cut?depthName(state.depth)+' comparison':'whole objects'}`:planning&&!tested?'ANCHORED A / B · SECTION HIDDEN':state.cut?`${depthName(state.depth)} plane · y = ${state.depth+1}`:'Whole objects'
  $('.orbit-hint').hidden=blind
  $('#interaction-note').textContent=blind?'Classify the views first. Objects and verdicts are hidden until you answer.':showingC?'B and C both reproduce all three silhouettes and the retained section. Choosing another comparison plane adds no measurement.':state.practice?'A/B always refer to the original two examples. A test compares that pair; a recorded observation constrains all possible shapes.':state.index===0&&!result.witnessB?'All three sections determine the reference.':recorded?'This section is evidence. The current examples are regenerated from all measurements.':'A display cut compares examples. Recording adds evidence from the fixed built-in reference.'
  let rayText=''
  if(!blind&&state.ray){const {view,cell:[u,v]}=state.ray,axis={FRONT:'Z',RIGHT:'X',TOP:'Y'}[view],marked=drawing.views[view].some(c=>c[0]===u&&c[1]===v),hits=result.hull.filter(p=>rayContains(p,state.ray)).length;rayText=`${view.toLowerCase()} (${u+1}, ${v+1}) · ray along ${axis}. ${marked?hits?`${hits} permitted positions; at least one must be occupied.`:'Marked, but all positions are excluded by other views: contradiction.':'Empty: every position on this ray must be empty.'}`}
  $('#ray-note').textContent=blind?'':rayText||'Tap a marked or empty cell below to see its ray and corresponding voxels.'
  viewport.setAttribute('aria-label',blind?'Objects hidden until your diagnosis':reassessing?'Original A rejected; original B survives; other solutions have not yet been assessed':showingC?`Valid C and original B; ${proof.caption} ${proof.measuredSummary}`:anchored?'Original anchored examples A and B; selected view cells show their projection rays':!result.consistent?'No valid reconstruction; permitted cells shown for diagnosing the contradiction':!result.witnessB?'Two views of the same unique shape':'Two current valid examples recomputed from observations')
  moveProbe(state.depth);document.body.dataset.phase=blind?'blind':reassessing?'reassess':planning?'plan':'revealed';document.body.dataset.ready='true';document.body.dataset.case=state.practice?`case-${state.index+1}`:drawing.id
}
function resetCase(index){endProbe();Object.assign(state,{index,cut:false,exploded:false,depth:0,observations:[],lesson:newLesson(),ray:null});renderState()}
document.querySelectorAll('button[data-case]').forEach(b=>b.addEventListener('click',()=>resetCase(Number(b.dataset.case))))
$('#practice').addEventListener('click',()=>{state.practice=true;resetCase(state.index)})
$('#explore').addEventListener('click',()=>{endProbe();state.practice=false;state.cut=false;renderState()})
document.querySelectorAll('[data-answer]').forEach(b=>b.addEventListener('click',()=>{
 if(state.lesson.recorded){state.lesson=reassess(state.lesson,b.dataset.answer);const proof=counterexample(state.lesson,{...fixtures[state.index],sections:state.observations},analyze(fixtures[state.index]));if(proof){state.depth=proof.focus[1];state.cut=true;state.exploded=true;state.ray=null}}
 else{state.lesson=diagnose(state.lesson,b.dataset.answer);state.exploded=state.index===0;state.ray=null}
 renderState()
}))
$('#counterexample-toggle').addEventListener('click',()=>{
 const proof=counterexample(state.lesson,{...fixtures[state.index],sections:state.observations},analyze(fixtures[state.index]))
 if(!proof)return
 state.lesson=reviewCounterexample(state.lesson,!state.lesson.showingC)
 state.depth=state.lesson.showingC?proof.focus[1]:state.observations[0].y;state.cut=true;state.ray=null;renderState()
})
$('#test-plane').addEventListener('click',()=>{state.lesson=testPlane(state.lesson,state.depth,analyze(fixtures[state.index]));state.cut=true;renderState()})
$('#section').addEventListener('click',()=>{state.cut=!state.cut;renderState()})
$('#explode').addEventListener('click',()=>{state.exploded=!state.exploded;renderState()})
$('#record').addEventListener('click',()=>{
 if(state.practice)state.lesson=record(state.lesson,analyze(fixtures[state.index]),state.depth)
 const d={...fixtures[0],sections:state.observations}
 state.observations=state.observations.some(s=>s.y===state.depth)?state.observations.filter(s=>s.y!==state.depth):withSection(d,slice(specimen,state.depth)).sections
 state.cut=true;renderState()
})
$('#depth').addEventListener('input',event=>{chooseDepth(Number(event.target.value));renderState()})
$('#reset').addEventListener('click',()=>{endProbe();orbit.target.set(0,.35,0);camera.position.set(1.1,1.8,3.2);orbit.update()})
const resize=()=>{needsRender=true;const {width,height}=viewport.getBoundingClientRect();camera.aspect=width/height;camera.updateProjectionMatrix();renderer.setSize(width,height)}
new ResizeObserver(resize).observe(viewport);resize();renderState()
renderer.setAnimationLoop(()=>{if(orbit.update()||needsRender){renderer.render(scene,camera);needsRender=false}})
window.addEventListener('pagehide',()=>{
 renderer.setAnimationLoop(null);orbit.dispose()
 for(const resource of [cubeGeometry,edgeGeometry,amberMaterial,tealMaterial,edgeMaterial,plateGeometry,plateMaterial,probeGeometry,probeMaterial,railGeometry,railMaterial,frameGeometry,frameMaterial,comparisonFrameMaterial,differenceMaterial,rayGeometry,rayMaterial,hitMaterial,rejectedMaterial,ground.geometry,ground.material])resource.dispose()
 keyLight.shadow.dispose();renderer.dispose()
},{once:true})
