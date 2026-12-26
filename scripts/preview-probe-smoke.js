module.exports = async (page) => {
  await page.setViewportSize({width: 1440, height: 1100})
  await page.reload()
  await page.waitForFunction(() => document.body.dataset.ready === 'true')
  await page.getByRole('button', {name:'Explore freely',exact:true}).click()
  const at = await page.evaluate(async () => {
    const THREE = await import('./vendor/three.module.js')
    const bounds = document.querySelector('canvas').getBoundingClientRect()
    const camera = new THREE.PerspectiveCamera(32, bounds.width / bounds.height, .05, 50)
    camera.position.set(1.1, 1.8, 3.2)
    camera.lookAt(0, .35, 0)
    camera.updateMatrixWorld()
    const point = new THREE.Vector3(0, .12, .48).project(camera)
    return {
      x: bounds.left + (point.x + 1) * bounds.width / 2,
      y: bounds.top + (1 - point.y) * bounds.height / 2,
    }
  })
  await page.mouse.move(at.x, at.y)
  await page.mouse.down()
  await page.mouse.move(at.x, at.y - 110, {steps: 20})
  await page.mouse.up()
  const selected = await page.locator('#depth-name').innerText()
  if (selected !== 'Upper plane') throw new Error(`3D probe drag did not select Upper: ${selected}`)
  return {passed: true, interaction: 'raycast 3D probe pointer drag', selected}
}
