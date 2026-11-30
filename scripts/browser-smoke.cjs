/* Run against a local demo server: npm install --no-save --prefix /tmp/campusiq-ui playwright
 * NODE_PATH=/tmp/campusiq-ui/node_modules node scripts/browser-smoke.cjs
 * Requires Chromium installed with `npx playwright install chromium`.
 * Uses synthetic demo accounts and creates demo records; never run on production.
 */
const {chromium}=require('playwright');
const assert=require('node:assert/strict');
const fs=require('node:fs');
(async()=>{
 const base=process.env.BASE_URL||'http://127.0.0.1:8080';
 const output=process.env.SCREENSHOT_DIR||'/tmp/campusiq-previews';fs.mkdirSync(output,{recursive:true});
 const browser=await chromium.launch({headless:true,executablePath:process.env.CHROMIUM_PATH||(fs.existsSync('/usr/bin/chromium')?'/usr/bin/chromium':undefined),args:['--no-sandbox']});
 const page=await browser.newPage({viewport:{width:1440,height:1000}});
 const errors=[];page.on('pageerror',e=>errors.push(e.message));
 let checks=0;
 const ready=async title=>{await page.getByRole('heading',{name:title,exact:true,level:1}).waitFor();checks++;};
 const nav=async(name,title=name)=>{await page.locator('nav').getByRole('button',{name,exact:true}).click();await ready(title);};
 const login=async role=>{await page.goto(base);await page.getByRole('button',{name:role,exact:true}).click();await page.getByRole('button',{name:'Sign in to your workspace'}).click();await ready('Overview');};
 const logout=async()=>{await page.getByRole('button',{name:'Sign out',exact:true}).click();await page.getByRole('heading',{name:'Your campus, connected.'}).waitFor();};
 const save=async()=>{await page.locator('dialog').getByRole('button',{name:'Save',exact:false}).click();await page.locator('dialog').waitFor({state:'hidden'});checks++;};
 try {
  await page.goto(base);await page.screenshot({path:output+'/login-desktop.png',fullPage:true});
  await login('Student');await page.screenshot({path:output+'/student-dashboard.png',fullPage:true});
  await nav('Attendance','My attendance');assert.equal(await page.locator('tbody tr').count(),12);checks++;
  await nav('Academic records');await page.getByText('Midterm',{exact:true}).waitFor();
  await nav('Student insights');await page.getByText('SYNTHETIC DEMO',{exact:true}).first().waitFor();
  await nav('Assignments');await page.getByRole('button',{name:'View & submit'}).first().click();
  await page.getByLabel('Your work').fill('<script>window.__xss=true</script> My answer explains encapsulation and REST validation.');
  await page.getByRole('button',{name:'Submit assignment',exact:true}).click();await page.locator('dialog').waitFor({state:'hidden'});checks++;
  await logout();
  await login('Faculty');await page.screenshot({path:output+'/faculty-dashboard.png',fullPage:true});
  await nav('Attendance');await page.getByRole('button',{name:'Create session',exact:true}).click();
  await page.getByLabel('Period',{exact:true}).fill('2');await save();
  await page.getByRole('combobox',{name:'Attendance for Dharan',exact:true}).selectOption('PRESENT');
  await page.getByRole('combobox',{name:'Attendance for Meera S',exact:true}).selectOption('ABSENT');
  await page.getByRole('button',{name:'Save attendance'}).click();await page.getByText('Saved successfully.').waitFor();
  await page.getByRole('combobox',{name:'Attendance for Dharan',exact:true}).waitFor();checks++;
  await nav('Assignments');
  await page.locator('section.panel').filter({has:page.getByRole('heading',{name:'Build a RESTful student directory',exact:true})}).getByRole('button',{name:'Review submissions'}).click();
  await page.getByRole('button',{name:'Review',exact:true}).click();
  assert.equal(await page.evaluate(()=>window.__xss),undefined);checks++;
  await page.getByLabel('Score / 100').fill('92');await page.getByLabel('Feedback',{exact:true}).fill('Strong use of encapsulation. Add an error-handling example.');await save();
  await page.getByRole('button',{name:'Create assignment',exact:true}).click();
  await page.getByLabel('Assignment title').fill('Browser acceptance assignment');
  await page.getByLabel('Instructions').fill('Demonstrate a validated REST API and explain the response codes.');await save();
  await page.getByRole('heading',{name:'Browser acceptance assignment'}).waitFor();checks++;
  await nav('Academic records');await page.getByRole('button',{name:'Record marks'}).click();
  await page.getByLabel('Assessment name').fill('Browser Lab');await page.getByLabel('Score',{exact:true}).fill('89');await save();
  await page.getByText('Browser Lab',{exact:true}).waitFor();checks++;
  await logout();
  await login('Admin');await page.screenshot({path:output+'/admin-dashboard.png',fullPage:true});
  await nav('Departments & courses');await page.getByRole('button',{name:'Add department',exact:true}).click();
  await page.getByLabel('Code',{exact:true}).fill('IT');await page.getByLabel('Department name').fill('Information Technology');await save();
  await page.getByRole('button',{name:'Add course',exact:true}).click();await page.getByLabel('Course code').fill('IT501');await page.getByLabel('Course name').fill('Secure Web Applications');await page.getByLabel('Department',{exact:true}).selectOption({label:'Information Technology'});await save();
  await nav('People');await page.getByRole('button',{name:'Add person'}).click();
  await page.getByLabel('Full name').fill('Browser Student');await page.getByLabel('Email',{exact:true}).fill('browser.student@campusiq.local');await page.getByLabel('Roll / employee number').fill('IT-001');await page.getByLabel('Initial password').fill('Browser-Password-2026!');await save();
  await page.getByText('Browser Student',{exact:true}).waitFor();checks++;
  await nav('My classes');await page.getByRole('button',{name:'Create offering'}).click();
  await page.getByLabel('Course',{exact:true}).selectOption({label:'IT501 · Secure Web Applications'});await save();
  const newCard=page.locator('section.panel').filter({has:page.getByRole('heading',{name:'Secure Web Applications',exact:true})});
  await newCard.getByRole('button',{name:'Manage',exact:true}).click();
  await page.getByLabel('Enroll a student').selectOption({label:'Browser Student · IT-001'});await page.getByRole('button',{name:'Enroll student',exact:true}).click();await page.locator('dialog').waitFor({state:'hidden'});checks++;
  await nav('Overview');
  await page.setViewportSize({width:390,height:844});await page.screenshot({path:output+'/admin-mobile.png',fullPage:true});
  assert.ok(await page.evaluate(()=>document.documentElement.scrollWidth<=window.innerWidth),'Mobile page must not overflow horizontally');checks++;
  await page.getByRole('button',{name:'Toggle navigation'}).click();await page.locator('nav').getByRole('button',{name:'Student insights',exact:true}).click();await ready('Student insights');
  assert.ok(await page.evaluate(()=>document.documentElement.scrollWidth<=window.innerWidth),'Insight cards must fit mobile width');checks++;
  await page.screenshot({path:output+'/insights-mobile.png',fullPage:true});
  assert.deepEqual(errors,[],'No uncaught browser errors');
  console.log(JSON.stringify({status:'PASS',ui_checks:checks,viewports:['1440x1000','390x844'],roles:['ADMIN','FACULTY','STUDENT'],workflows:['login','attendance','submissions','grading','assignments','marks','departments','courses','accounts','offerings','enrollment','mobile navigation','stored text escaping'],screenshots:output},null,2));
 } finally {await browser.close();}
})().catch(e=>{console.error(e);process.exit(1);});
