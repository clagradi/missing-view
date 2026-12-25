import * as THREE from 'three'
import {OrbitControls} from './vendor/OrbitControls.js'
import {analyze, project, slice, withSection, compareSection} from './solver.mjs'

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
const state={index:0,cut:false,exploded:false,depth:0,observations:[]}
const specimen=analyze(fixtures[0]).witnessB
const depthName=y=>['Lower','Middle','Upper'][y]
const plateGeometry=new THREE.CylinderGeometry(.56,.56,.018,80)
const plateMaterial=new THREE.MeshStandardMaterial({color:0xd9e1d3,roughness:.9})
const probeMaterial=new THREE.MeshStandardMaterial({color:0x54b8a2,roughness:.3,metalness:.25})
const probe=new THREE.Mesh(new THREE.SphereGeometry(.055,24,16),probeMaterial)
probe.position.set(0,.12,.48)
scene.add(probe)
const rail=new THREE.Mesh(new THREE.CylinderGeometry(.009,.009,.4,16),new THREE.MeshStandardMaterial({color:0x6a8c82,metalness:.25,roughness:.6}))
rail.position.set(0,.32,.48);scene.add(rail)
const planes=[]
let movingProbe=null
const raycaster=new THREE.Raycaster()
const pointer=new THREE.Vector2()
function moveProbe(fraction){
 probe.position.y=.12+fraction*.2
 for(const frame of planes)frame.position.y=.12+fraction*(state.exploded?.275:.2)
}
renderer.domElement.addEventListener('pointerdown',event=>{
 const rect=renderer.domElement.getBoundingClientRect()
 pointer.set((event.clientX-rect.left)/rect.width*2-1,-(event.clientY-rect.top)/rect.height*2+1)
 raycaster.setFromCamera(pointer,camera)
 if(raycaster.intersectObject(probe).length){
  event.stopImmediatePropagation();orbit.enabled=false
  movingProbe={y:event.clientY,depth:state.depth}
  renderer.domElement.setPointerCapture(event.pointerId)
  state.cut=true;renderState()
 }
},true)
renderer.domElement.addEventListener('pointermove',event=>{
 if(!movingProbe)return
 event.stopImmediatePropagation()
 const fraction=Math.max(0,Math.min(2,movingProbe.depth+(movingProbe.y-event.clientY)/renderer.domElement.clientHeight*8))
 const index=Math.round(fraction)
 if(index!==state.depth){state.depth=index;renderState()}
 moveProbe(fraction)
},true)
renderer.domElement.addEventListener('pointerup',event=>{
 if(!movingProbe)return
 event.stopImmediatePropagation();movingProbe=null;orbit.enabled=true;moveProbe(state.depth)
},true)
let lastEvidence

function renderState(){
  while(content.children.length) content.remove(content.children[0])
  const drawing={...fixtures[state.index],sections:state.observations}
  const recorded=state.observations.some(s=>s.y===state.depth)
  const result=analyze(drawing)
  const comparison=result.consistent?compareSection(result,state.depth):null
  planes.length=0
  lastEvidence=result
  const forced=new Set(result.forced.map(v=>v.join(',')))
  const spacing=state.exploded?.275:.2
  function addModel(points,offset){
    const group=new THREE.Group()
    group.position.x=offset
    group.position.z=.04
    for(const point of points){
      if(state.cut&&point[1]!==state.depth)continue
      const mesh=new THREE.Mesh(cubeGeometry,forced.has(point.join(','))?tealMaterial:amberMaterial)
      mesh.position.set((point[0]-1)*spacing,(point[1])*spacing+.12,(point[2]-1)*spacing)
      mesh.castShadow=true
      mesh.receiveShadow=true
      const edges=new THREE.LineSegments(edgeGeometry,edgeMaterial)
      mesh.add(edges)
      group.add(mesh)
    }
    const frame=new THREE.LineSegments(new THREE.EdgesGeometry(new THREE.BoxGeometry(.68,.008,.68)),new THREE.LineBasicMaterial({color:0x4aa78e}))
    frame.position.set(offset,.12+state.depth*spacing,.04)
    content.add(frame);planes.push(frame)
    const plate=new THREE.Mesh(plateGeometry,plateMaterial)
    plate.position.y=0
    plate.receiveShadow=true
    group.add(plate)
    content.add(group)
  }
  addModel(result.consistent?result.witnessA:result.hull,-.76)
  addModel(result.witnessB??(result.consistent?result.witnessA:[]),.76)
  for(const [view,id]of[['FRONT','front'],['RIGHT','right'],['TOP','top']]){
    const grid=document.getElementById(id)
    const marked=new Set(drawing.views[view].map(p=>p.join(',')))
    grid.replaceChildren()
    for(let v=2;v>=0;v--)for(let u=0;u<3;u++){
      const c=document.createElement('span')
      c.className='cell'+(marked.has(`${u},${v}`)?' marked':'')+(result.conflicts.some(x=>x.view===view&&x.cell[0]===u&&x.cell[1]===v)?' conflict':'')
      c.setAttribute('aria-label',`${view.toLowerCase()} cell ${u+1}, ${v+1}: ${marked.has(`${u},${v}`)?'marked':'empty'}`)
      grid.append(c)
    }
  }
  document.querySelectorAll('[data-case]').forEach(b=>b.setAttribute('aria-pressed',String(Number(b.dataset.case)===state.index)))
  document.querySelector('#section').setAttribute('aria-pressed',String(state.cut))
  document.querySelector('#explode').setAttribute('aria-pressed',String(state.exploded))
  document.querySelector('#record').setAttribute('aria-pressed',String(recorded))
  document.querySelector('#record').disabled=state.index!==0||!state.cut
  document.querySelector('#record').firstChild.textContent=recorded?'Erase observation ':'Record specimen section '
  document.querySelector('#scene-mode').textContent=state.cut?`${depthName(state.depth)} plane · y = ${state.depth+1}`:'Whole objects'
  document.querySelector('#count-a').textContent=result.consistent?`${result.witnessA.length} occupied cells`:'Compatible volume'
  document.querySelector('#count-b').textContent=result.witnessB?`${result.witnessB.length} occupied cells`:result.consistent?'Same unique object':'No valid object'
  const status=document.querySelector('#status')
  status.textContent=result.consistent?(result.ambiguous?'AMBIGUOUS':'DETERMINED'):'INCONSISTENT'
  status.className='status '+(result.consistent?(result.ambiguous?'amber':'teal'):'coral')
  document.querySelector('.finding').style.borderColor=result.consistent?(result.ambiguous?'#bb8b55':'#5d9c8b'):'#c76e58'
  document.querySelector('#finding-title').textContent=state.index===0&&!result.witnessB?'The specimen is determined.':recorded?'An observation is recorded.':state.index===0?'Which plane can distinguish them?':state.index===1?'Only one shape survives.':'One mark has no possible source.'
  document.querySelector('#finding-text').textContent=recorded?`${state.observations.length} measured layer${state.observations.length===1?'':'s'} retained. The count below shows which cells must be present.`:state.index===0?(comparison.distinguishesWitnesses?`${depthName(state.depth)} differs. A has ${comparison.a.length} cells and B has ${comparison.b.length}. This plane can reject one of the displayed hypotheses.`:'Both displayed hypotheses agree on this layer. Measuring it cannot choose between them, although it can constrain other shapes.'): state.index===1?'The right view confines the staircase to one cell in depth. Every occupied cell is required.':"The coral front cell needs a voxel at height 2, but the right view rules out that entire row."
  document.querySelector('#forced-count').textContent=`${result.forced.length} forced · ${result.hull.length-result.forced.length} optional`
  const proof=document.querySelector('#proof')
  proof.replaceChildren()
  const strong=document.createElement('strong')
  if(result.consistent){proof.append(document.createTextNode(result.witnessB?'Both witnesses reproduce ':'The unique shape reproduces '));strong.textContent='every observation.'}
  else{proof.append(document.createTextNode('Every candidate fails '));strong.textContent='front cell (1, 2).'}
  proof.append(strong)
  document.querySelector('#section').lastChild.textContent=state.cut?' Whole objects':' Open section'
  document.querySelector('#depth').value=state.depth
  document.querySelector('#depth-name').textContent=`${depthName(state.depth)} plane${recorded?' · recorded':''}`
  const note=document.querySelector('#comparison')
  note.textContent=!result.consistent?'An impossible drawing has no valid pair to compare.':!result.witnessB?'Every cell is determined by the observations.':comparison.distinguishesWitnesses?`A shows ${comparison.a.length} cells. B shows ${comparison.b.length}. This section distinguishes the displayed pair.`:`Both hypotheses show ${comparison.a.length} cells. This section cannot choose between A and B.`
  note.className=comparison?.distinguishesWitnesses?'different':''
  document.querySelector('#interaction-note').textContent=state.index===0&&!result.witnessB?'All three sections are recorded. Exactly one arrangement satisfies every observation.':recorded?'This section is evidence. The two shapes satisfy all observations so far.':state.cut?'This display cut compares the two shapes. Record the specimen section to add evidence.':'Pinch or drag the teal probe to choose a physical section plane. No new evidence is added until you record it.'
  moveProbe(state.depth)
  viewport.setAttribute('aria-label',state.index===0?(!result.witnessB?'Two views of one fully determined shape':state.observations.length?'Two shapes that agree on every recorded section':'Two three-dimensional voxel objects, one with an empty centre'):state.index===1?'Two matching views of a staircase determined by its three silhouettes':'A drawing with an impossible front mark and no matching three-dimensional object')
  document.body.dataset.ready='true'
  document.body.dataset.case=drawing.id
}
document.querySelectorAll('[data-case]').forEach(b=>b.addEventListener('click',()=>{Object.assign(state,{index:Number(b.dataset.case),cut:false,exploded:false,depth:0,observations:[]});renderState()}))
document.querySelector('#section').addEventListener('click',()=>{state.cut=!state.cut;renderState()})
document.querySelector('#explode').addEventListener('click',()=>{state.exploded=!state.exploded;renderState()})
document.querySelector('#record').addEventListener('click',()=>{const d={...fixtures[0],sections:state.observations};state.observations=state.observations.some(s=>s.y===state.depth)?state.observations.filter(s=>s.y!==state.depth):withSection(d,slice(specimen,state.depth)).sections;state.cut=true;renderState()})
document.querySelector('#depth').addEventListener('input',event=>{state.depth=Number(event.target.value);state.cut=true;renderState()})
document.querySelector('#reset').addEventListener('click',()=>{orbit.target.set(0,.35,0);camera.position.set(1.1,1.8,3.2);orbit.update()})
const resize=()=>{const {width,height}=viewport.getBoundingClientRect();camera.aspect=width/height;camera.updateProjectionMatrix();renderer.setSize(width,height)}
new ResizeObserver(resize).observe(viewport)
resize()
renderState()
renderer.setAnimationLoop(()=>{orbit.update();renderer.render(scene,camera)})
