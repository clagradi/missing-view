module.exports = async (page) => {
  const failures = []
  const browserErrors = []
  const requests = []
  let checks = 0
  page.on('pageerror', error => browserErrors.push(String(error)))
  page.on('response', response => { if (response.status() >= 400) failures.push(`${response.status()} ${response.url()}`) })
  page.on('request', request => requests.push(request.url()))
  const check = (condition, message) => { checks++; if (!condition) throw new Error(message) }
  await page.setViewportSize({width: 1440, height: 1050})
  await page.reload()
  await page.waitForFunction(() => document.body.dataset.ready === 'true')
  check(await page.locator('#status').innerText() === 'AMBIGUOUS', 'initial case must remain ambiguous')
  check(await page.locator('#count-a').innerText() === '27 occupied cells', 'solid witness missing')
  check(await page.locator('#count-b').innerText() === '26 occupied cells', 'shell witness missing')
  await page.screenshot({path: 'evidence/preview-desktop.png', fullPage: true})
  check((await page.locator('#comparison').innerText()).includes('Both hypotheses show 9'), 'outer section must retain the displayed pair')
  await page.getByRole('button', {name:'Open section',exact:true}).click()
  await page.locator('#depth').fill('1')
  check((await page.locator('#comparison').innerText()).includes('distinguishes'), 'middle section must distinguish the displayed pair')
  check(await page.locator('#section').getAttribute('aria-pressed') === 'true', 'section display did not activate')
  check((await page.locator('#interaction-note').innerText()).includes('display cut'), 'display cut must be distinguished from evidence')
  await page.screenshot({path: 'evidence/preview-middle.png', fullPage: true})
  await page.getByRole('button', {name:'Separate cells',exact:true}).click()
  check(await page.locator('#explode').getAttribute('aria-pressed') === 'true', 'cell separation did not activate')
  await page.getByRole('button', {name:'Record specimen section',exact:true}).click()
  check(await page.locator('#record').getAttribute('aria-pressed') === 'true', 'section observation was not recorded')
  check(await page.locator('#count-a').innerText() === '26 occupied cells', 'solid not excluded after observation')
  check(await page.locator('#status').innerText() === 'AMBIGUOUS', 'section must not fabricate uniqueness')
  check((await page.locator('#forced-count').innerText()).startsWith('8 forced'), 'section cells must be forced')
  for(const layer of ['0','2']){
    await page.locator('#depth').fill(layer)
    check((await page.locator('#finding-text').innerText()).includes(layer==='0'?'Lower differs':'Upper differs'), 'wrong depth label for the new pair')
    await page.locator('#record').click()
  }
  check(await page.locator('#status').innerText()==='DETERMINED','third measurement did not determine the object')
  check((await page.locator('#interaction-note').innerText()).includes('Exactly one'), 'wrong final evidence note')
  for(const layer of ['1','2','0']){
    await page.locator('#depth').fill(layer)
    await page.locator('#record').click()
  }
  check(await page.locator('#count-a').innerText() === '27 occupied cells', 'removing section did not restore initial observations')
  await page.getByRole('button', {name:'02 Every cell determined ↗',exact:true}).click()
  check(await page.locator('#status').innerText() === 'DETERMINED', 'staircase should be unique')
  check(await page.locator('#forced-count').innerText() === '6 forced · 0 optional', 'staircase proof is wrong')
  check(await page.locator('#record').isDisabled(), 'unavailable section action must be disabled')
  await page.getByRole('button', {name:'03 One impossible mark ↗',exact:true}).click()
  check(await page.locator('#status').innerText() === 'INCONSISTENT', 'contradiction should fail')
  check(await page.locator('.grid .conflict').count() === 1, 'exact conflicting cell was not localized')
  check((await page.locator('#proof').innerText()).includes('(1, 2)'), 'conflicting coordinates are missing')
  await page.getByRole('button', {name:'01 The hidden centre ↗',exact:true}).click()
  await page.getByRole('button', {name:'Separate cells',exact:true}).click()
  await page.getByRole('button', {name:'Reset view',exact:true}).click()
  await page.setViewportSize({width:390,height:844})
  check(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth), 'mobile layout overflows horizontally')
  await page.screenshot({path:'evidence/preview-mobile.png',fullPage:true})
  check(browserErrors.length === 0, `browser errors: ${browserErrors.join('; ')}`)
  check(failures.length === 0, `HTTP errors: ${failures.join('; ')}`)
  check(requests.every(url => url.startsWith(new URL('.', page.url()).href) || url.startsWith('data:')), 'preview made a nonlocal network request')
  await page.setViewportSize({width:1440,height:1050})
  return {passed:true, checks, browserErrors, httpErrors:failures, sameSiteOnly:true, sizes:['1440x1050','390x844']}
}
