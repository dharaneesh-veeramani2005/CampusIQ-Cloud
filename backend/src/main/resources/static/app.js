'use strict';
// Bearer tokens remain in memory. Refreshing the page requires a new sign-in.
const state = { token: null, user: null, tab: 'overview', offeringId: null, sessionId: null, enrollmentId: null, page: 0, cache: {}, generation: 0 };
const $ = selector => document.querySelector(selector);
const esc = value => String(value ?? '').replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const icons = {
 cap:'M3 9 12 4 21 9 12 14ZM6 11v6q6 5 12 0v-6M21 9v7',
 grid:'M3 3h7v7H3zM14 3h7v7h-7zM3 14h7v7H3zM14 14h7v7h-7z',
 book:'M12 5c-3-2-6-2-9-1v15c3-1 6-1 9 1 3-2 6-2 9-1V4c-3-1-6-1-9 1Zm0 0v15',
 people:'M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2M16 4a4 4 0 0 1 0 8M22 21v-2a4 4 0 0 0-3-3.87M13 7a4 4 0 1 1-8 0 4 4 0 0 1 8 0',
 calendar:'M5 4h14a2 2 0 0 1 2 2v14H3V6a2 2 0 0 1 2-2M7 2v4M17 2v4M3 10h18M8 15l3 3 5-5',
 file:'M14 2H5v20h14V7ZM14 2v6h5M8 12h8M8 16h6',
 chart:'M4 3v17h17M8 15v-4M13 15V7M18 15v-7',
 spark:'m12 3 2.7 6.3L21 12l-6.3 2.7L12 21l-2.7-6.3L3 12l6.3-2.7ZM20 2v4M18 4h4',
 settings:'M12 8a4 4 0 1 1 0 8 4 4 0 0 1 0-8M12 2v3M12 19v3M2 12h3M19 12h3M5 5l2 2M17 17l2 2M5 19l2-2M17 7l2-2',
 logout:'M9 4H3v16h6M9 12h12M17 8l4 4-4 4',
 plus:'M12 5v14M5 12h14',
 arrow:'M5 12h14M14 7l5 5-5 5',
 close:'M6 6l12 12M6 18 18 6',
 menu:'M4 6h16M4 12h16M4 18h16',
 shield:'M12 3 3 7v5c0 5 9 9 9 9s9-4 9-9V7ZM8 12l3 3 5-6',
 clock:'M12 8v5l3 2M22 12a10 10 0 1 1-20 0 10 10 0 0 1 20 0',
 building:'M4 21V3h16v18M8 7h2M14 7h2M8 11h2M14 11h2M10 21v-5h4v5'
};
const icon = name => `<svg class="icon" viewBox="0 0 24 24" aria-hidden="true"><path d="${icons[name] || icons.book}"/></svg>`;
const brand = () => `<div class="brand"><div class="brand-mark">${icon('cap')}</div><div>CampusIQ<span class="sub">CLOUD WORKSPACE</span></div></div>`;
const names = {overview:'Overview',classes:'My classes',attendance:'Attendance',assignments:'Assignments',records:'Academic records',insights:'Student insights',coach:'AI learning coach',people:'People',catalog:'Departments & courses',planner:'My planner',calendar:'Calendar',announcements:'Announcements',analytics:'Learning analytics',settings:'Account settings'};
const admin = () => state.user?.role === 'ADMIN';
const student = () => state.user?.role === 'STUDENT';
const percent = value => value == null ? 'No data' : `${Number(value).toFixed(1)}%`;
const date = value => value ? new Date(`${value.substring(0,10)}T12:00:00Z`).toLocaleDateString('en-IN',{day:'numeric',month:'short',year:'numeric',timeZone:'UTC'}) : '—';
const today = () => new Date().toISOString().slice(0,10);
const badge = (text,color='blue') => `<span class="badge ${color}">${esc(text)}</span>`;
const button = (text,action,id='',type='secondary') => `<button type="button" class="btn ${type}" data-action="${action}" data-id="${esc(id)}">${esc(text)}</button>`;
const empty = (title,detail='') => `<div class="empty">${icon('book')}<div>${esc(title)}</div><p>${esc(detail)}</p></div>`;
const options = (items,key,label,selected='') => items.map(item => `<option value="${esc(item[key])}" ${String(item[key])===String(selected)?'selected':''}>${esc(typeof label==='function'?label(item):item[label])}</option>`).join('');
const input = (label,name,value='',type='text',extra='') => `<label>${esc(label)}<input name="${name}" type="${type}" value="${esc(value)}" ${extra} required></label>`;
const select = (label,name,content,extra='') => `<label>${esc(label)}<select name="${name}" ${extra} required>${content}</select></label>`;
const table = (head,rows) => rows.length ? `<div class="table-wrap"><table><thead><tr>${head.map(h=>`<th scope="col">${esc(h)}</th>`).join('')}</tr></thead><tbody>${rows.map(r=>`<tr>${r.map(c=>`<td>${c}</td>`).join('')}</tr>`).join('')}</tbody></table></div>` : empty('Nothing here yet','New records will appear here as you work.');
let toastTimer;
function toast(message,error=false) { const el=$('#toast');el.textContent=message;el.className=`visible${error?' error':''}`;clearTimeout(toastTimer);toastTimer=setTimeout(()=>el.className='',7000); }
async function api(path,{method='GET',body}={}) {
    const headers={Accept:'application/json'};
    if(state.token)headers.Authorization=`Bearer ${state.token}`;
    if(body!==undefined)headers['Content-Type']='application/json';
    const response=await fetch(`/api${path}`,{method,headers,body:body===undefined?undefined:JSON.stringify(body)});
    const data=response.status===204?null:await response.json().catch(()=>({detail:'The server returned an unreadable response.'}));
    if(!response.ok) {
        if(response.status===401 && state.token) { state.token=null;state.user=null;closeModal();renderLogin(); }
        const errors=data?.errors?` ${Object.entries(data.errors).map(([key,value])=>`${key}: ${value}`).join('; ')}`:'';
        throw new Error((data?.detail||`Request failed (${response.status})`)+errors);
    }
    return data;
}
function renderLogin() {
    state.generation++;
    const demo=['localhost','127.0.0.1'].includes(location.hostname);
    $('#app').innerHTML=`<div class="login"><section class="login-story">${brand()}<div class="login-pitch"><div class="eyebrow">A CONNECTED CAMPUS STARTS HERE</div><h1>Less administration.<br><span>More possibility.</span></h1><p>One thoughtful workspace for your classes, your students, and every step of the academic journey.</p><div class="login-features"><div class="row">${icon('people')}A dedicated space for every role</div><div class="row">${icon('chart')}A clearer view of academic progress</div><div class="row">${icon('shield')}Secure access to the information you need</div></div></div><footer>CampusIQ Cloud · Built for better learning</footer></section><section class="login-form-wrap" id="main"><div class="login-form"><div class="eyebrow">WELCOME TO CAMPUSIQ</div><h2>Your campus, connected.</h2><p>Sign in with your institutional account to continue.</p><form data-form="login">${input('Email address','email','','email','autocomplete="username" maxlength="190"')}${input('Password','password','','password','autocomplete="current-password" maxlength="72"')}<button class="btn" type="submit">Sign in to your workspace</button></form><div class="login-security">Your role and access are assigned by your administrator.</div>${demo?`<div class="demo-box"><strong>Explore the local demo</strong><p>Requires the demo profile. These accounts are never created in production.</p><div class="row">${['Admin','Faculty','Student'].map(r=>button(r,'demo',r.toLowerCase(),'secondary')).join('')}</div></div>`:''}</div></section></div>`;
}
function shell() {
    const tabs=[['overview','grid'],['planner','check'],['calendar','calendar'],['announcements','bell'],['classes','book'],['attendance','calendar'],['assignments','file'],['records','chart'],['analytics','chart'],['insights','spark'],['coach','spark']];
    if(admin())tabs.push(['people','people'],['catalog','building']);
    $('#app').innerHTML=`<div class="shell"><aside class="sidebar">${brand()}<div class="nav-label">WORKSPACE</div><nav class="nav" aria-label="Main navigation">${tabs.map(([tab,i])=>`<button data-action="tab" data-id="${tab}" class="${state.tab===tab?'active':''}" ${state.tab===tab?'aria-current="page"':''}>${icon(i)}${names[tab]}</button>`).join('')}<button data-action="tab" data-id="settings" class="${state.tab==='settings'?'active':''}">${icon('settings')}Account settings</button></nav><div class="sidebar-bottom"><div class="workspace-note"><strong>Every learner. Every milestone.</strong>Plan your day, stay connected, and turn academic signals into useful next steps.</div><div class="account"><div class="avatar">${esc(state.user.name.split(' ').map(n=>n[0]).slice(0,2).join(''))}</div><div><strong>${esc(state.user.name)}</strong><small>${esc(state.user.role.toLowerCase())} workspace</small></div><button data-action="logout" title="Sign out" aria-label="Sign out">${icon('logout')}</button></div></div></aside><div class="workspace"><header class="topbar"><button class="menu-toggle" data-action="menu" aria-label="Toggle navigation">${icon('menu')}</button><div class="breadcrumb">Workspace <b>/ &nbsp; ${names[state.tab]}</b></div><div class="topbar-right"><button class="search-launch" data-action="search" aria-label="Search workspace">${icon('search')}<span>Search workspace</span><kbd>Ctrl K</kbd></button><button class="icon-button" data-action="theme" aria-label="Toggle dark mode">${icon('moon')}</button><span class="date">${new Date().toLocaleDateString('en-IN',{weekday:'short',day:'numeric',month:'short',year:'numeric'})}</span><span class="online">Signed in</span><div class="avatar">${esc(state.user.name[0])}</div></div></header><main id="main"><div id="content" aria-live="polite"><div class="loading">Loading your workspace…</div></div><footer class="footer"><span>CampusIQ Cloud · Academic workspace</span><span>Times and assignment deadlines use UTC</span></footer></main></div></div>`;
}
function heading(title,subtitle,action='') { return `<div class="page-heading"><div><div class="eyebrow">YOUR ACADEMIC WORKSPACE</div><h1>${esc(title)}</h1><p>${esc(subtitle)}</p></div>${action}</div>`; }
async function refresh() {
    if(!state.user)return;
    const generation=++state.generation;
    shell();
    try {
        state.cache.offerings=await api('/offerings');
        if(!state.cache.offerings.some(o=>o.id===Number(state.offeringId)))state.offeringId=state.cache.offerings[0]?.id;
        const html=await views[state.tab]();
        if(generation===state.generation && $('#content'))$('#content').innerHTML=html;
    }catch(error){if(generation===state.generation && $('#content'))$('#content').innerHTML=`<div class="error-panel">${esc(error.message)}<div class="row">${button('Try again','refresh')}</div></div>`;}
}
function classPicker(extra='') {
    return `<div class="toolbar">${select('Class','class-picker',options(state.cache.offerings,'id',o=>`${o.code} · ${o.term} · ${o.section}`,state.offeringId),'data-change="class"')}${extra}</div>`;
}
const classEmpty = () => heading(names[state.tab],'Academic information for your assigned classes.')+empty('No classes assigned','An administrator can create an offering and enroll students.');
async function catalogData() {
    const [departments,courses,faculty]=await Promise.all([api('/admin/departments'),api('/admin/courses'),api('/admin/faculty')]);
    Object.assign(state.cache,{departments,courses,faculty});
}
const views={
    async overview() { return workspaceOverview(); },
    async classes() {
        return heading(admin()?'Class offerings':'My classes','A course, a term, and a group of people learning together.',admin()?button('Create offering','offering-new','',''):'')+
            `<div class="cards">${state.cache.offerings.map(o=>`<section class="panel"><div class="row spread"><div class="course-icon">${icon('book')}</div>${badge(o.code)}</div><h3>${esc(o.course)}</h3><p>${esc(o.faculty)}</p><div class="card-meta"><span>${esc(o.term)}</span><span>Section ${esc(o.section)}</span></div><div class="card-footer row wrap">${button('Open class','class-open',o.id,'')}${admin()?button('Manage','offering-manage',o.id):''}</div></section>`).join('')}</div>${!state.cache.offerings.length?empty('No class offerings yet','Create courses and faculty accounts before adding an offering.'):''}`;
    },
    async attendance() {
        if(!state.offeringId)return classEmpty();
        const [sessions,roster]=await Promise.all([api(`/offerings/${state.offeringId}/sessions`),api(`/offerings/${state.offeringId}/enrollments`)]);
        Object.assign(state.cache,{sessions,roster});
        if(student()) {
            const detail=roster.length?await api(`/enrollments/${roster[0].id}/academic`):null;
            return heading('My attendance','A transparent view of your recorded class participation.')+classPicker()+`<section class="panel"><div class="panel-head"><h2>Attendance history</h2>${badge(`${detail?.attendance.length||0} records`,'gray')}</div><div class="notice">Unmarked sessions are not counted as absent. Excused sessions are excluded from the attendance percentage.</div>${table(['Date','Period','Status'],(detail?.attendance||[]).map(a=>[date(a.date),a.period,badge(a.status,a.status==='PRESENT'?'green':a.status==='ABSENT'?'red':'gray')]))}</section>`;
        }
        if(!sessions.some(s=>s.id===Number(state.sessionId)))state.sessionId=sessions[0]?.id;
        const marks=state.sessionId?await api(`/sessions/${state.sessionId}/attendance`):[];
        return heading('Attendance','Record participation accurately, one class session at a time.',button('Create session','session-new','',''))+
            classPicker(sessions.length?select('Session','session-picker',options(sessions,'id',s=>`${date(s.sessionDate)} · Period ${s.period}`,state.sessionId),'data-change="session"'):'')+
            `<section class="panel"><div class="panel-head"><div><h2>Class register</h2><small>Changes are saved together. Unselected students remain unmarked.</small></div>${badge(`${roster.length} students`,'gray')}</div>${!sessions.length?empty('Create your first session','Choose a class date and period to start recording attendance.'):!roster.length?empty('No enrolled students','Ask an administrator to enroll students in this class.'):`<form data-form="attendance">${table(['Student','Roll number','Attendance'],roster.map(e=>[esc(e.student),esc(e.rollNumber),`<select name="mark-${e.id}" aria-label="Attendance for ${esc(e.student)}"><option value="">Unmarked</option>${['PRESENT','ABSENT','EXCUSED'].map(status=>`<option ${marks.find(m=>m.enrollmentId===e.id)?.status===status?'selected':''}>${status}</option>`).join('')}</select>`]))}<div class="dialog-actions"><button class="btn" type="submit">Save attendance</button></div></form>`}</section>`;
    },
    async assignments() {
        if(!state.offeringId)return classEmpty();
        const assignments=await api(`/offerings/${state.offeringId}/assignments`);state.cache.assignments=assignments;
        return heading('Assignments',student()?'Understand the task. Make progress. Share your work.':'Create meaningful work and give students useful feedback.',!student()?button('Create assignment','assignment-new','',''):'')+classPicker()+
            `<div class="cards">${assignments.map(a=>`<section class="panel"><div class="row spread"><div class="course-icon">${icon('file')}</div>${badge(a.dueDate<today()?'CLOSED':'OPEN',a.dueDate<today()?'gray':'green')}</div><h3>${esc(a.title)}</h3><p>${esc(a.description.slice(0,125))}${a.description.length>125?'…':''}</p><div class="card-meta"><span>Due ${date(a.dueDate)}</span><span>${a.maxScore} points</span></div><div class="card-footer row wrap">${button(student()?'View & submit':'Review submissions','assignment-open',a.id,'')}${!student()?button('Edit','assignment-edit',a.id):''}</div></section>`).join('')}</div>${!assignments.length?empty('No assignments in this class','Assignments will appear here when faculty creates them.'):''}`;
    },
    async records() {
        if(!state.offeringId)return classEmpty();
        const roster=await api(`/offerings/${state.offeringId}/enrollments`);state.cache.roster=roster;
        if(!roster.some(e=>e.id===Number(state.enrollmentId)))state.enrollmentId=roster[0]?.id;
        const detail=state.enrollmentId?await api(`/enrollments/${state.enrollmentId}/academic`):null;
        state.cache.academic=detail;
        return heading('Academic records','Assessment results and feedback in one place.',!student()&&detail?button('Record marks','record-new','',''):'')+
            classPicker(!student()&&roster.length?select('Student','enrollment-picker',options(roster,'id',e=>`${e.student} · ${e.rollNumber}`,state.enrollmentId),'data-change="enrollment"'):'')+
            `<div class="grid"><section class="panel"><div class="panel-head"><div><h2>Assessment results</h2><small>${esc(detail?.enrollment.student||'No enrolled students')}</small></div>${icon('chart')}</div>${table(['Assessment','Score','Percentage',''],(detail?.records||[]).map(r=>[esc(r.assessment),`${r.score} / ${r.maxScore}`,percent(r.score/r.maxScore*100),!student()?button('Update','record-edit',r.id,'ghost'):'']))}</section><section class="panel"><div class="panel-head"><h2>Submission feedback</h2>${icon('file')}</div>${(detail?.submissions||[]).map(s=>`<div class="list-item"><div><h3>Submission #${s.id} · ${date(s.submittedAt)}</h3><p>${esc(s.feedback||'Awaiting faculty feedback')}</p></div><div class="end">${badge(s.score==null?'PENDING':`${s.score} points`,s.score==null?'amber':'green')}</div></div>`).join('')||empty('No submissions yet')}</section></div>`;
    },
    async insights() {
        const insights=await api('/insights');state.cache.insights=insights;
        return heading('Student insights','Understand the signals. Choose a supportive next step.')+
            `<div class="notice amber">Attendance risk and study recommendations are rule-based. The performance model is separate and displays its provenance. Predictions support discussion; they must not determine grades or disciplinary decisions.</div><div class="cards">${insights.map(i=>`<section class="panel"><div class="row spread"><div class="course-icon">${icon('spark')}</div>${badge(i.attendanceRisk.replaceAll('_',' '),i.attendanceRisk==='HIGH'?'red':i.attendanceRisk==='WATCH'?'amber':i.attendanceRisk==='ON_TRACK'?'green':'gray')}</div><h3>${esc(i.student)}</h3><p>${esc(i.course)}</p><div class="mini-metrics"><div><strong>${i.attendancePercent==null?'—':Math.round(i.attendancePercent)+'%'}</strong><small>Attendance</small></div><div><strong>${i.academicPercent==null?'—':Math.round(i.academicPercent)+'%'}</strong><small>Assessments</small></div><div><strong>${i.submissionRate==null?'—':Math.round(i.submissionRate*100)+'%'}</strong><small>Past-due submitted</small></div></div><small>${i.present} present · ${i.absent} absent · ${i.excused} excused · ${i.unmarkedSessions} unmarked</small><ul class="tips">${i.recommendations.map(t=>`<li>${esc(t)}</li>`).join('')}</ul><div class="model-box"><div class="row spread"><strong>Performance model</strong>${badge(i.prediction.provenance==='SYNTHETIC_DEMO'?'SYNTHETIC DEMO':i.prediction.provenance.replaceAll('_',' '),'gray')}</div>${i.prediction.available?`<div class="probability">${percent(i.prediction.failureProbability*100)}</div><small>Estimated failure probability</small>`:''}<p>${esc(i.prediction.message)}</p></div></section>`).join('')}</div>${!insights.length?empty('No student insights yet','Enroll students and record academic activity to begin.'):''}`;
    },
    async people() {
        const result=await api(`/admin/users?page=${state.page}&size=20`);state.cache.users=result.content;
        return heading('People','Manage student and faculty access while retaining academic history.',button('Add person','user-new','',''))+
            `<section class="panel"><div class="panel-head"><h2>Campus directory</h2>${badge(`${result.totalElements} accounts`,'gray')}</div>${table(['Person','Role','Account status','Actions'],result.content.map(u=>[`<strong>${esc(u.name)}</strong><small>${esc(u.email)}</small>`,badge(u.role),badge(u.active?'ACTIVE':'DISABLED',u.active?'green':'gray'),button('Manage','user-edit',u.id,'ghost')]))}<div class="pagination">${state.page>0?button('Previous','page',state.page-1):''}<span>Page ${state.page+1} of ${Math.max(1,result.totalPages)}</span>${!result.last?button('Next','page',state.page+1):''}</div></section>`;
    },
    async catalog() {
        await catalogData();
        return heading('Departments & courses','Build the academic catalog before creating class offerings.')+
            `<div class="grid"><section class="panel"><div class="panel-head"><h2>Departments</h2>${button('Add department','department-new','','ghost')}</div>${table(['Code','Department','Actions'],state.cache.departments.map(d=>[badge(d.code),esc(d.name),button('Edit','department-edit',d.id,'ghost')+button('Delete','department-delete',d.id,'danger')]))}</section><section class="panel"><div class="panel-head"><h2>Courses</h2>${button('Add course','course-new','','ghost')}</div>${table(['Course','Credits','Actions'],state.cache.courses.map(c=>[`<strong>${esc(c.code)} · ${esc(c.name)}</strong><small>${esc(c.department)}</small>`,c.credits,button('Edit','course-edit',c.id,'ghost')+button('Delete','course-delete',c.id,'danger')]))}</section></div>`;
    },
    async settings() {
        return heading('Account settings','Keep your campus account secure.')+`<section class="panel"><div class="panel-head"><div><h2>Change password</h2><small>${esc(state.user.email)}</small></div>${icon('shield')}</div><div class="notice">Use at least 12 characters and at most 72 UTF-8 bytes. Changing your password signs you out on all devices.</div><form data-form="password"><div class="form-grid">${input('Current password','currentPassword','','password','autocomplete="current-password" maxlength="72"')}${input('New password','newPassword','','password','autocomplete="new-password" minlength="12" maxlength="72"')}</div><button class="btn" type="submit">Update password</button></form></section>`;
    }
};
function modal(title,body) { const d=$('#dialog');d.innerHTML=`<div class="panel-head"><h2 id="dialog-title">${esc(title)}</h2><button type="button" class="close-btn" data-action="close" aria-label="Close dialog">${icon('close')}</button></div><div class="dialog-body">${body}</div>`;if(!d.open)d.showModal(); }
function closeModal(){ $('#dialog')?.close(); }
function formModal(title,kind,body,id='') {modal(title,`<form data-form="${kind}" data-id="${esc(id)}">${body}<div class="dialog-actions">${button('Cancel','close')}<button class="btn" type="submit">Save</button></div></form>`);}
async function assignmentOpen(id) {
    const assignment=state.cache.assignments.find(a=>a.id===Number(id));
    const submissions=await api(`/assignments/${id}/submissions`);state.cache.submissions=submissions;
    const mine=submissions[0];
    let body=`<div class="row spread">${badge(assignment.dueDate<today()?'CLOSED':'OPEN',assignment.dueDate<today()?'gray':'green')}<small>Due ${date(assignment.dueDate)} · ${assignment.maxScore} points</small></div><p class="assignment-description">${esc(assignment.description)}</p>`;
    if(student()) {
        if(mine)body+=`<div class="notice">Submitted ${date(mine.submittedAt)}. ${mine.score==null?'Awaiting review.':`Score: ${mine.score} / ${assignment.maxScore}. ${esc(mine.feedback)}`}</div>`;
        if(assignment.dueDate>=today() && mine?.score==null)body+=`<form data-form="submission" data-id="${id}"><label>Your work<textarea name="content" maxlength="10000" required>${esc(mine?.content||'')}</textarea></label><button class="btn" type="submit">${mine?'Update submission':'Submit assignment'}</button></form>`;
        else if(mine)body+=`<p class="assignment-description">${esc(mine.content)}</p>`;
        else body+=empty('The submission deadline has passed');
    }else body+=table(['Student','Submitted','Score',''],submissions.map(s=>[esc(s.student),date(s.submittedAt),s.score==null?'Pending':`${s.score} / ${assignment.maxScore}`,button('Review','grade-open',s.id,'ghost')]))+`<div class="dialog-actions">${button('Delete assignment','assignment-delete',id,'danger')}</div>`;
    modal(assignment.title,body);
}
async function manageOffering(id) {
    const offering=state.cache.offerings.find(o=>o.id===Number(id));
    const [roster,students]=await Promise.all([api(`/offerings/${id}/enrollments`),api('/admin/students')]);
    state.cache.roster=roster;state.cache.students=students;
    const eligible=students.filter(s=>s.active&&!roster.some(e=>e.studentId===s.id));
    modal(`${offering.code} · Class management`,`<div class="notice">${esc(offering.course)} · ${esc(offering.term)} · Section ${esc(offering.section)}<br>Faculty: ${esc(offering.faculty)}</div>${eligible.length?`<form data-form="enroll" data-id="${id}">${select('Enroll a student','studentId',options(eligible,'id',s=>`${s.name} · ${s.identifier}`))}<button class="btn" type="submit">Enroll student</button></form>`:''}<div class="panel-head"><h3>Enrolled students</h3></div>${table(['Student','Roll number',''],roster.map(e=>[esc(e.student),esc(e.rollNumber),button('Remove','enrollment-delete',e.id,'danger')]))}<div class="dialog-actions">${button('Reassign faculty','offering-edit',id)}${button('Delete offering','offering-delete',id,'danger')}</div>`);
}
const actions={
    demo(id) { const f=$('[data-form="login"]');f.email.value=`${id}@campusiq.local`;f.password.value='CampusDemo!2026'; },
    async tab(id){if(!views[id])return;closeModal();state.tab=id;state.sessionId=null;state.enrollmentId=null;await refresh();},
    async refresh(){await refresh();},
    menu(){ $('.shell').classList.toggle('menu-open'); },
    close(){closeModal();},
    async logout(){try{await api('/auth/logout',{method:'POST'});}finally{state.token=null;state.user=null;state.cache={};closeModal();renderLogin();}},
    async page(id){state.page=Number(id);await refresh();},
    async 'class-open'(id){state.offeringId=Number(id);state.tab='assignments';await refresh();},
    async 'offering-manage'(id){await manageOffering(id);},
    async 'offering-new'(){await offeringForm();},
    async 'offering-edit'(id){await offeringForm(id);},
    async 'user-new'(){
        await catalogData();
        if(!state.cache.departments.length)throw new Error('Create a department first.');
        formModal('Add a campus account','user',`<div class="form-grid">${input('Full name','name','','text','maxlength="100"')}${input('Email','email','','email','maxlength="190"')}${select('Role','role','<option>STUDENT</option><option>FACULTY</option>')}${select('Department','departmentId',options(state.cache.departments,'id','name'))}${input('Roll / employee number','identifier','','text','maxlength="30"')}${input('Initial password','password','','password','autocomplete="new-password" minlength="12" maxlength="72"')}</div><p class="muted">Share the initial password through your institution’s approved channel. The user can change it in account settings.</p>`);
    },
    'user-edit'(id){const u=state.cache.users.find(x=>x.id===Number(id));formModal('Manage account','user-update',`${input('Full name','name',u.name,'text','maxlength="100"')}<input type="hidden" name="version" value="${u.version}">${select('Account status','active',`<option value="true" ${u.active?'selected':''}>Active</option>${u.role!=='ADMIN'?`<option value="false" ${!u.active?'selected':''}>Disabled</option>`:''}`)}<div class="notice">Disabling an account revokes access and preserves its academic records.</div>`,id);},
    'department-new'(){departmentForm();},'department-edit'(id){departmentForm(id);},
    async 'course-new'(){await courseForm();},async 'course-edit'(id){await courseForm(id);},
    'session-new'(){if(!state.offeringId)throw new Error('Create a class offering first.');formModal('Create a class session','session',`<div class="form-grid">${input('Class date (UTC)','sessionDate',today(),'date',`max="${today()}"`)}${input('Period','period',1,'number','min="1" max="12" step="1"')}</div>`);},
    'assignment-new'(){assignmentForm();},'assignment-edit'(id){assignmentForm(id);},
    async 'assignment-open'(id){await assignmentOpen(id);},
    'grade-open'(id){const s=state.cache.submissions.find(x=>x.id===Number(id));const a=state.cache.assignments.find(x=>x.id===s.assignmentId);formModal(`Review ${s.student}'s submission`,'grade',`<p class="assignment-description">${esc(s.content)}</p><input type="hidden" name="version" value="${s.version}">${input(`Score / ${a.maxScore}`,'score',s.score??'','number',`min="0" max="${a.maxScore}" step="1"`)}<label>Feedback<textarea name="feedback" maxlength="2000">${esc(s.feedback||'')}</textarea></label>`,id);},
    'record-new'(){recordForm();},'record-edit'(id){recordForm(id);},
};
for(const [action,path,noun] of [
    ['department-delete','/admin/departments/','department'],['course-delete','/admin/courses/','course'],
    ['offering-delete','/admin/offerings/','class offering'],['enrollment-delete','/admin/enrollments/','enrollment'],['assignment-delete','/assignments/','assignment']]) {
    actions[action]=id=>modal(`Delete ${noun}?`,`<p>This removes the ${noun}. Existing related academic records will prevent deletion.</p><form data-form="delete" data-path="${path}${Number(id)}"><div class="dialog-actions">${button('Cancel','close')}<button class="btn danger" type="submit">Delete ${noun}</button></div></form>`);
}
function departmentForm(id) {const d=state.cache.departments?.find(x=>x.id===Number(id));formModal(d?'Edit department':'Add department','department',`${input('Code','code',d?.code||'','text','pattern="[A-Z0-9_-]{2,20}" maxlength="20"')}${input('Department name','name',d?.name||'','text','maxlength="100"')}`,id||'');}
async function courseForm(id) {await catalogData();if(!state.cache.departments.length)throw new Error('Create a department first.');const c=state.cache.courses.find(x=>x.id===Number(id));formModal(c?'Edit course':'Add course','course',`<div class="form-grid">${input('Course code','code',c?.code||'','text','pattern="[A-Z0-9_-]{2,20}" maxlength="20"')}${input('Credits','credits',c?.credits||3,'number','min="1" max="10" step="1"')}${input('Course name','name',c?.name||'','text','maxlength="100"')}${select('Department','departmentId',options(state.cache.departments,'id','name',c?.departmentId))}</div>`,id||'');}
async function offeringForm(id) {await catalogData();const o=state.cache.offerings.find(x=>x.id===Number(id));const faculty=state.cache.faculty.filter(f=>f.active);if(!state.cache.courses.length||!faculty.length)throw new Error('Create a course and an active faculty account first.');formModal(o?'Reassign faculty':'Create class offering','offering',`<div class="form-grid">${select('Course','courseId',options(state.cache.courses,'id',c=>`${c.code} · ${c.name}`,o?.courseId))}${select('Faculty','facultyId',options(faculty,'id','name',o?.facultyId))}${input('Academic term','term',o?.term||'2026–27 / Semester 5','text',`maxlength="30" ${o?'readonly':''}`)}${input('Section','section',o?.section||'A','text',`maxlength="20" ${o?'readonly':''}`)}</div>${o?'<div class="notice">Only the faculty assignment can change for an existing offering.</div>':''}`,id||'');if(o)$('[name="courseId"]').disabled=true;}
function assignmentForm(id) {if(!state.offeringId)throw new Error('Select a class first.');const a=state.cache.assignments?.find(x=>x.id===Number(id));formModal(a?'Edit assignment':'Create assignment','assignment',`${input('Assignment title','title',a?.title||'','text','maxlength="150"')}<label>Instructions<textarea name="description" maxlength="5000" required>${esc(a?.description||'')}</textarea></label><div class="form-grid">${input('Due date (end of day, UTC)','dueDate',a?.dueDate||today(),'date',`min="${today()}"`)}${input('Maximum score','maxScore',a?.maxScore||100,'number','min="1" max="1000" step="1"')}</div>`,id||'');}
function recordForm(id) {const r=state.cache.academic?.records.find(x=>x.id===Number(id));formModal(r?'Update assessment':'Record assessment','record',`${input('Assessment name','assessment',r?.assessment||'','text',`maxlength="100" ${r?'readonly':''}`)}<div class="form-grid">${input('Score','score',r?.score??'','number','min="0" step="1"')}${input('Maximum score','maxScore',r?.maxScore||100,'number','min="1" max="1000" step="1"')}</div><div class="notice">Using an existing assessment name updates that student’s result.</div>`);}
const numeric = (data,keys) => {for(const key of keys)if(key in data)data[key]=Number(data[key]);return data;};
async function submitForm(form) {
    const kind=form.dataset.form,id=form.dataset.id;
    const data=Object.fromEntries(new FormData(form));
    numeric(data,['departmentId','credits','facultyId','courseId','studentId','period','maxScore','score','version']);
    if(kind==='coach-simulation') {await simulateCoach(form);return;}
    if(kind==='login') {const result=await api('/auth/login',{method:'POST',body:data});state.token=result.accessToken;state.user=result.user;state.tab='overview';state.page=0;state.offeringId=null;await refresh();return;}
    if(kind==='password') {await api('/auth/password',{method:'PUT',body:data});state.token=null;state.user=null;renderLogin();toast('Password updated. Sign in with your new password.');return;}
    if(kind==='task') {numeric(data,['version']);data.completed=data.completed==='true';await api(`/workspace/tasks${id?'/'+id:''}`,{method:id?'PUT':'POST',body:data});}
    else if(kind==='announcement') {data.offeringId=data.offeringId?Number(data.offeringId):null;await api('/workspace/announcements',{method:'POST',body:data});}
    else if(kind==='attendance') {
        const marks=Object.entries(data).filter(([k,v])=>k.startsWith('mark-')&&v).map(([k,status])=>({enrollmentId:Number(k.slice(5)),status}));
        if(!marks.length)throw new Error('Select at least one attendance status.');
        await api(`/sessions/${state.sessionId}/attendance`,{method:'PUT',body:{marks}});
    }else if(kind==='user')await api('/admin/users',{method:'POST',body:data});
    else if(kind==='user-update'){data.active=data.active==='true';await api(`/admin/users/${id}`,{method:'PUT',body:data});if(Number(id)===state.user.id)state.user.name=data.name;}
    else if(kind==='department')await api(`/admin/departments${id?'/'+id:''}`,{method:id?'PUT':'POST',body:data});
    else if(kind==='course')await api(`/admin/courses${id?'/'+id:''}`,{method:id?'PUT':'POST',body:data});
    else if(kind==='offering'){if(id)data.courseId=state.cache.offerings.find(o=>o.id===Number(id)).courseId;await api(`/admin/offerings${id?'/'+id:''}`,{method:id?'PUT':'POST',body:data});}
    else if(kind==='enroll')await api(`/admin/offerings/${id}/enrollments`,{method:'POST',body:data});
    else if(kind==='session'){const s=await api(`/offerings/${state.offeringId}/sessions`,{method:'POST',body:data});state.sessionId=s.id;}
    else if(kind==='assignment')await api(`/offerings/${state.offeringId}/assignments${id?'/'+id:''}`,{method:id?'PUT':'POST',body:data});
    else if(kind==='submission')await api(`/assignments/${id}/submission`,{method:'PUT',body:data});
    else if(kind==='grade')await api(`/submissions/${id}/grade`,{method:'PUT',body:data});
    else if(kind==='record')await api(`/enrollments/${state.enrollmentId}/records`,{method:'PUT',body:data});
    else if(kind==='delete')await api(form.dataset.path,{method:'DELETE'});
    else throw new Error('Unsupported form.');
    closeModal();toast('Saved successfully.');await refresh();
}
document.addEventListener('click',async event=>{
    const target=event.target.closest('[data-action]');if(!target)return;
    const action=actions[target.dataset.action];if(!action)return;
    target.disabled=true;
    try{await action(target.dataset.id);}catch(error){toast(error.message,true);}finally{target.disabled=false;}
});
document.addEventListener('submit',async event=>{
    const form=event.target.closest('form[data-form]');if(!form)return;event.preventDefault();
    const submit=form.querySelector('button[type="submit"]');if(submit.disabled)return;submit.disabled=true;
    try{await submitForm(form);}catch(error){toast(error.message,true);}finally{submit.disabled=false;}
});
document.addEventListener('change',async event=>{
    const mode=event.target.dataset.change;if(!mode)return;
    if(mode==='class'){state.offeringId=Number(event.target.value);state.sessionId=null;state.enrollmentId=null;}
    if(mode==='session')state.sessionId=Number(event.target.value);
    if(mode==='enrollment')state.enrollmentId=Number(event.target.value);
    await refresh();
});
renderLogin();
