'use strict';
// Academic data and task state stay on the server. Only the color preference is local.
Object.assign(icons,{
 search:'m21 21-5-5M18 10a8 8 0 1 1-16 0 8 8 0 0 1 16 0',
 bell:'M18 8a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9M10 21h4',
 check:'M9 12l2 2 4-4M21 12a9 9 0 1 1-18 0 9 9 0 0 1 18 0',
 moon:'M20 15a9 9 0 0 1-11-11 9 9 0 1 0 11 11',
 download:'M12 3v12m-4-4 4 4 4-4M4 16v5h16v-5'
});
try { document.documentElement.dataset.theme=localStorage.getItem('campusiq-theme') || (matchMedia('(prefers-color-scheme: dark)').matches?'dark':'light'); } catch (_) {}
const workspaceState={taskFilter:'open',noticeFilter:'all',analyticsFilter:'all',month:today().slice(0,7),day:today(),search:''};
const taskColor=t=>t.priority==='HIGH'?'red':t.priority==='MEDIUM'?'amber':'gray';
const isLate=t=>!t.completed&&t.dueDate<today();
const taskDue=t=>t.completed?'Completed':isLate(t)?`Overdue · ${date(t.dueDate)}`:t.dueDate===today()?'Due today':date(t.dueDate);
const metric=(value,label,detail,i)=>`<section class="stat"><div class="stat-top"><span>${esc(label)}</span><div class="stat-icon">${icon(i)}</div></div><div class="stat-value">${esc(value)}</div><small>${esc(detail)}</small></section>`;
async function workspaceData() {
 const [tasks,notices,agenda]=await Promise.all([api('/workspace/tasks'),api('/workspace/announcements'),api('/workspace/agenda')]);
 Object.assign(state.cache,{tasks,notices,agenda});return {tasks,notices,agenda};
}
function taskRow(t) {
 return `<div class="task-row ${t.completed?'task-done':''}"><button class="task-check ${t.completed?'checked':''}" data-action="task-toggle" data-id="${t.id}" aria-label="${esc((t.completed?'Reopen ':'Complete ')+t.title)}" aria-pressed="${t.completed}">${t.completed?icon('check'):''}</button><div class="task-copy"><strong>${esc(t.title)}</strong><small class="${isLate(t)?'text-danger':''}">${esc(taskDue(t))}</small></div>${badge(t.priority,taskColor(t))}${button('Edit','task-edit',t.id,'ghost')}</div>`;
}
function noticeCard(n,compact=false) {
 return `<article class="notice-card ${!n.read?'unread':''}"><div class="row spread wrap"><span class="notice-audience">${icon(n.offeringId?'book':'building')}${esc(n.audience)}</span>${badge(n.read?'Read':'Unread',n.read?'gray':'blue')}</div><h3>${esc(n.title)}</h3><p class="notice-body">${esc(compact?n.body.slice(0,150)+(n.body.length>150?'…':''):n.body)}</p><div class="row spread wrap notice-foot"><small>${esc(n.author)} · ${date(n.createdAt)}</small><div class="row wrap">${!n.read?button('Mark as read','notice-read',n.id,'ghost'):''}${!compact&&n.canArchive?button('Archive','notice-archive',n.id,'ghost'):''}</div></div></article>`;
}
function agendaRow(a) {
 const done=['SUBMITTED','GRADED'].includes(a.status);
 return `<div class="agenda-row"><div class="date-tile"><strong>${Number(a.dueDate.slice(8,10))}</strong><span>${new Date(a.dueDate+'T12:00:00Z').toLocaleDateString('en',{month:'short',timeZone:'UTC'})}</span></div><div class="task-copy"><button class="text-button" data-action="agenda-open" data-id="${a.id}">${esc(a.title)}</button><small>${esc(a.course)} · ${a.maxScore} points${a.score!=null?` · Scored ${a.score}`:''}</small></div>${badge(a.status,done?'green':a.status==='MISSING'?'red':'blue')}</div>`;
}
async function workspaceOverview() {
 const [d,insights,w]=await Promise.all([api('/dashboard'),api('/insights'),workspaceData()]);
 state.cache.insights=insights;
 const open=w.tasks.filter(t=>!t.completed),late=open.filter(isLate),unread=w.notices.filter(n=>!n.read);
 const upcoming=w.agenda.filter(a=>a.dueDate>=today()).slice(0,4);
 const attendance=insights.filter(i=>i.attendancePercent!=null);
 const average=attendance.length?attendance.reduce((s,i)=>s+i.attendancePercent,0)/attendance.length:null;
 const support=insights.filter(i=>['HIGH','WATCH'].includes(i.attendanceRisk));
 const completed=w.tasks.filter(t=>t.completed).length;
 const completion=w.tasks.length?Math.round(completed/w.tasks.length*100):0;
 return heading('Overview','Your campus, in focus. Make today a little more productive.',button('Add task','task-new','',''))+
 `<section class="focus-hero"><div class="hero-copy"><div class="eyebrow">${esc(state.user.role)} WORKSPACE · CAMPUSIQ</div><h2>A clearer view.<br>A stronger next step.</h2><p>Welcome back, ${esc(state.user.name.split(' ')[0])}. ${open.length?`You have ${open.length} personal task${open.length===1?'':'s'} to move forward.`:'Your personal planner is clear.'} ${unread.length?`${unread.length} unread announcement${unread.length===1?'':'s'} are waiting.`:'You’re up to date with your announcements.'}</p><div class="row wrap">${button('Open my planner','tab','planner','hero-primary')}${button('View calendar','tab','calendar','hero-secondary')}</div></div><div class="focus-score"><svg viewBox="0 0 120 120" role="img" aria-label="${completion}% of personal tasks completed"><circle class="ring-track" cx="60" cy="60" r="48"/><circle class="ring-fill" cx="60" cy="60" r="48" stroke-dasharray="${completion*3.016} 301.6"/><text x="60" y="58" text-anchor="middle">${completion}%</text><text class="ring-caption" x="60" y="77" text-anchor="middle">COMPLETE</text></svg><span>${completed} of ${w.tasks.length} personal tasks</span></div></section>`+
 `<div class="stats">${metric(student()?d.courses:d.students,student()?'Enrolled courses':'Students',student()?'Your learning this semester':'Across your permitted workspace',student()?'book':'people')}${metric(open.length,'Open tasks',late.length?`${late.length} overdue · take a look`:'Your personal action list','check')}${metric(average==null?'—':Math.round(average)+'%','Average attendance','Mean of recorded enrollment rates','calendar')}${metric(unread.length,'Unread announcements','From the latest 100 visible posts','bell')}</div>`+
 `<div class="dashboard-columns"><div class="stack"><section class="panel"><div class="panel-head"><div><div class="eyebrow">MAKE ROOM FOR PROGRESS</div><h2>Your next actions</h2></div>${button('Planner','tab','planner','ghost')}</div>${open.slice(0,4).map(taskRow).join('')||empty('A little breathing room','Add a task to plan your next step.')}</section><section class="panel"><div class="panel-head"><div><h2>Your learning spaces</h2><small>${state.cache.offerings.length} class offerings connected to you</small></div>${button('All classes','tab','classes','ghost')}</div><div class="course-strip">${state.cache.offerings.slice(0,3).map((o,i)=>`<button class="course-tile tone-${i}" data-action="class-open" data-id="${o.id}"><span class="row spread">${icon('book')}<span>${esc(o.code)}</span></span><strong>${esc(o.course)}</strong><small>${esc(o.faculty)}</small><span class="course-term">${esc(o.term)} · ${esc(o.section)}</span></button>`).join('')||empty('No classes assigned')}</div></section><section class="panel"><div class="panel-head"><div><h2>Academic pulse</h2><small>Current records, ready for a thoughtful review</small></div>${button('Analytics','tab','analytics','ghost')}</div><div class="pulse-grid"><div><strong>${support.length}</strong><span>Enrollments below 75% attendance</span></div><div><strong>${insights.filter(i=>i.academicPercent!=null).length}</strong><span>Enrollments with assessment data</span></div></div><p class="muted small-copy">${support.length?'A faculty conversation can help turn a signal into support.':'Keep recording attendance and assessments to build a useful picture.'}</p></section></div><div class="stack"><section class="panel"><div class="panel-head"><div><h2>On the horizon</h2><small>Upcoming assignment deadlines · UTC</small></div>${icon('calendar')}</div>${upcoming.map(agendaRow).join('')||empty('No upcoming assignments')}<div class="card-footer">${button('Full calendar','tab','calendar','ghost')}</div></section><section class="panel"><div class="panel-head"><div><h2>Campus updates</h2><small>Stay close to your community</small></div>${button('View all','tab','announcements','ghost')}</div>${w.notices.slice(0,2).map(n=>noticeCard(n,true)).join('')||empty('No announcements yet')}</section></div></div>`;
}
views.planner=async()=>{
 state.cache.tasks=await api('/workspace/tasks');
 const tasks=state.cache.tasks,done=tasks.filter(t=>t.completed).length;
 return heading('My planner','A private space for your goals, priorities, and next steps.',button('Add task','task-new','',''))+
 `<div class="stats planner-stats">${metric(tasks.filter(t=>!t.completed&&t.dueDate===today()).length,'Due today','Start with what matters now','clock')}${metric(tasks.filter(isLate).length,'Overdue','Reschedule or complete these tasks','calendar')}${metric(done,'Completed','Every small step counts','check')}</div>`+
 `<section class="panel"><div class="panel-head wrap"><div><h2>Make a little progress</h2><small>Private to your account · up to 200 tasks</small></div><div class="segmented" role="group" aria-label="Filter tasks">${[['open','Open'],['all','All'],['done','Completed']].map(([id,label])=>`<button data-action="task-filter" data-id="${id}" aria-pressed="${workspaceState.taskFilter===id}">${label}</button>`).join('')}</div></div><div id="task-list">${plannerRows()}</div></section>`;
};
function plannerRows(){return (state.cache.tasks||[]).filter(t=>workspaceState.taskFilter==='all'||(workspaceState.taskFilter==='done'?t.completed:!t.completed)).map(taskRow).join('')||empty('Nothing in this view','Create a task or switch filters to see your progress.');}
views.announcements=async()=>{
 state.cache.notices=await api('/workspace/announcements');
 const notices=state.cache.notices.filter(n=>workspaceState.noticeFilter!=='unread'||!n.read);
 return heading('Announcements','The latest updates from your campus and your classes.',!student()?button('Write announcement','notice-new','',''):'')+
 `<div class="toolbar spread"><p class="muted small-copy">Latest 100 visible announcements. Read status syncs with your account.</p><div class="segmented" role="group" aria-label="Filter announcements">${[['all','All updates'],['unread','Unread']].map(([id,label])=>`<button data-action="notice-filter" data-id="${id}" aria-pressed="${workspaceState.noticeFilter===id}">${label}</button>`).join('')}</div></div><div class="announcement-grid">${notices.map(n=>noticeCard(n)).join('')||empty('You’re all caught up','New updates will appear here when faculty or administrators post them.')}</div>`;
};
views.calendar=async()=>{
 await workspaceData();
 const first=new Date(workspaceState.month+'-01T12:00:00Z');
 const year=first.getUTCFullYear(),month=first.getUTCMonth(),count=new Date(Date.UTC(year,month+1,0)).getUTCDate();
 const offset=(first.getUTCDay()+6)%7;
 let cells=Array.from({length:offset},()=>'<div class="calendar-blank" aria-hidden="true"></div>').join('');
 for(let d=1;d<=count;d++) {
  const day=`${workspaceState.month}-${String(d).padStart(2,'0')}`;
  const assignments=state.cache.agenda.filter(a=>a.dueDate===day),tasks=state.cache.tasks.filter(t=>t.dueDate===day&&!t.completed);
  cells+=`<button class="calendar-day ${day===today()?'today':''} ${day===workspaceState.day?'selected':''}" data-action="calendar-day" data-id="${day}" aria-pressed="${day===workspaceState.day}" aria-label="${esc(date(day))}, ${assignments.length} assignments, ${tasks.length} open tasks"><span class="day-number">${d}</span>${assignments.length?`<span class="calendar-chip">${assignments.length} assignment${assignments.length===1?'':'s'}</span>`:''}${tasks.length?`<span class="calendar-chip task">${tasks.length} task${tasks.length===1?'':'s'}</span>`:''}</button>`;
 }
 return heading('Calendar','Bring assignment deadlines and personal plans into one view.',button('Add task','task-new','',''))+
 `<div class="calendar-layout"><section class="panel"><div class="panel-head wrap"><h2>${first.toLocaleDateString('en-IN',{month:'long',year:'numeric',timeZone:'UTC'})}</h2><div class="row">${button('Previous','calendar-month','-1','ghost')}${button('Today','calendar-today','','ghost')}${button('Next','calendar-month','1','ghost')}</div></div><div class="calendar-weekdays" aria-hidden="true">${['Mon','Tue','Wed','Thu','Fri','Sat','Sun'].map(x=>`<span>${x}</span>`).join('')}</div><div class="calendar-grid">${cells}</div><p class="small-copy muted calendar-note">Assignment dates and task dates use UTC. Select a day to see the details.</p></section><section class="panel calendar-detail"><div class="panel-head"><div><div class="eyebrow">DAILY AGENDA</div><h2>${date(workspaceState.day)}</h2></div></div>${state.cache.agenda.filter(a=>a.dueDate===workspaceState.day).map(agendaRow).join('')}${state.cache.tasks.filter(t=>t.dueDate===workspaceState.day).map(taskRow).join('')}${!state.cache.agenda.some(a=>a.dueDate===workspaceState.day)&&!state.cache.tasks.some(t=>t.dueDate===workspaceState.day)?empty('A clear day','Choose another day or add a personal task.'):''}</section></div>`;
};
views.analytics=async()=>{
 const reports=await api('/reports/academic');state.cache.reportRows=reports;
 const rows=filteredInsights();
 const byCourse=new Map();
 for(const i of rows){if(!byCourse.has(i.course))byCourse.set(i.course,[]);byCourse.get(i.course).push(i);}
 const average=(a,key)=>{const values=a.filter(i=>i[key]!=null);return values.length?values.reduce((s,i)=>s+i[key],0)/values.length:null;};
 const bar=(value,caption,kind)=>`<div class="chart-line"><div class="row spread"><span>${caption}</span><strong>${percent(value)}</strong></div><progress class="${kind}" max="100" value="${value??0}" aria-label="${caption}"></progress></div>`;
 return heading('Learning analytics','Understand today’s records. Give progress the right support.',button('Export CSV','analytics-export','',''))+
 `<div class="toolbar spread"><p class="small-copy muted">Enrollment averages · missing data excluded · ${rows.length} enrollments shown</p><div class="segmented" role="group" aria-label="Filter analytics">${[['all','All records'],['support','Attendance below 75%']].map(([id,label])=>`<button data-action="analytics-filter" data-id="${id}" aria-pressed="${workspaceState.analyticsFilter===id}">${label}</button>`).join('')}</div></div>`+
 `<div class="stats planner-stats">${metric(average(rows,'attendancePercent')==null?'—':Math.round(average(rows,'attendancePercent'))+'%','Mean attendance','Present / (present + absent)','calendar')}${metric(average(rows,'academicPercent')==null?'—':Math.round(average(rows,'academicPercent'))+'%','Mean assessment score','Equally weighted enrollment averages','chart')}${metric(rows.filter(i=>['HIGH','WATCH'].includes(i.attendanceRisk)).length,'Attendance follow-ups','A planning signal for faculty review','people')}</div>`+
 `<div class="grid">${[...byCourse].map(([course,items])=>`<section class="panel"><div class="panel-head"><div><h2>${esc(course)}</h2><small>${items.length} enrollment${items.length===1?'':'s'} in this view</small></div>${icon('chart')}</div>${bar(average(items,'attendancePercent'),'Attendance','')}${bar(average(items,'academicPercent'),'Assessments','teal')}<small>Current averages, not historical trends.</small></section>`).join('')}</div>`+
 `<section class="panel analytics-table"><div class="panel-head"><h2>Behind the numbers</h2>${button('Review insights','tab','insights','ghost')}</div>${table(['Student','Course','Attendance','Assessments','Attendance signal'],rows.map(i=>[esc(i.student),esc(i.course),percent(i.attendancePercent),percent(i.academicPercent),badge(i.attendanceRisk.replaceAll('_',' '),i.attendanceRisk==='HIGH'?'red':i.attendanceRisk==='WATCH'?'amber':i.attendanceRisk==='ON_TRACK'?'green':'gray')]))}</section>`;
};
function filteredInsights(){return (state.cache.reportRows||[]).filter(i=>workspaceState.analyticsFilter!=='support'||['HIGH','WATCH'].includes(i.attendanceRisk));}
function taskForm(id) {
 const t=(state.cache.tasks||[]).find(t=>t.id===Number(id));
 formModal(t?'Edit personal task':'Add personal task','task',`${input('Task title','title',t?.title||'','text','maxlength="160"')}<div class="form-grid">${input('Due date (UTC)','dueDate',t?.dueDate||(state.tab==='calendar'?workspaceState.day:today()),'date')}${select('Priority','priority',['HIGH','MEDIUM','LOW'].map(p=>`<option ${p===(t?.priority||'MEDIUM')?'selected':''}>${p}</option>`).join(''))}</div><input type="hidden" name="completed" value="${t?.completed||false}">${t?`<input type="hidden" name="version" value="${t.version}">`:''}<p class="muted small-copy">Only you can see or change this task.</p>${t?button('Delete task','task-delete',t.id,'danger'):''}`,id||'');
}
Object.assign(actions,{
 'task-new':()=>taskForm(), 'task-edit':id=>taskForm(id),
 async 'task-toggle'(id){const t=state.cache.tasks.find(t=>t.id===Number(id));await api(`/workspace/tasks/${id}`,{method:'PUT',body:{title:t.title,dueDate:t.dueDate,priority:t.priority,completed:!t.completed,version:t.version}});await refresh();},
 'task-delete'(id){modal('Delete personal task?',`<p>This removes the task from your planner.</p><form data-form="delete" data-path="/workspace/tasks/${Number(id)}"><div class="dialog-actions">${button('Cancel','close')}<button class="btn danger" type="submit">Delete task</button></div></form>`);},
 async 'task-filter'(id){workspaceState.taskFilter=id;await refresh();},
 async 'notice-filter'(id){workspaceState.noticeFilter=id;await refresh();},
 async 'notice-read'(id){await api(`/workspace/announcements/${id}/read`,{method:'PUT'});await refresh();},
 async 'notice-archive'(id){await api(`/workspace/announcements/${id}/archive`,{method:'PUT'});toast('Announcement archived.');await refresh();},
 'notice-new'(){if(student())return;formModal('Write an announcement','announcement',`${input('Announcement title','title','','text','maxlength="160"')}${select('Audience','offeringId',(admin()?'<option value="">Entire campus</option>':'')+options(state.cache.offerings,'id',o=>`${o.code} · ${o.term} · ${o.section}`))}<label>Message<textarea name="body" maxlength="4000" required></textarea></label><p class="muted small-copy">This appears in the selected audience’s announcement feed.</p>`);if(admin())$('[name="offeringId"]').required=false;},
 async 'agenda-open'(id){const a=state.cache.agenda.find(a=>a.id===Number(id));state.offeringId=a.offeringId;state.cache.assignments=await api(`/offerings/${a.offeringId}/assignments`);await assignmentOpen(id);},
 async 'calendar-day'(id){workspaceState.day=id;await refresh();},
 async 'calendar-month'(offset){const d=new Date(workspaceState.month+'-01T12:00:00Z');d.setUTCMonth(d.getUTCMonth()+Number(offset));workspaceState.month=d.toISOString().slice(0,7);workspaceState.day=workspaceState.month+'-01';await refresh();},
 async 'calendar-today'(){workspaceState.month=today().slice(0,7);workspaceState.day=today();await refresh();},
 async 'analytics-filter'(id){workspaceState.analyticsFilter=id;await refresh();},
 'analytics-export'(){const rows=filteredInsights();const columns=['Student','Course','Attendance percent','Assessment percent','Past-due submission rate','Attendance signal'];const safe=v=>{let s=String(v??'');if(/^\s*[=+@-]|^[\t\r\n]/.test(s))s="'"+s;return '"'+s.replaceAll('"','""')+'"';};const csv=[columns,...rows.map(i=>[i.student,i.course,i.attendancePercent,i.academicPercent,i.submissionRate,i.attendanceRisk])].map(row=>row.map(safe).join(',')).join('\r\n');const url=URL.createObjectURL(new Blob(['\uFEFF'+csv],{type:'text/csv;charset=utf-8'}));const link=document.createElement('a');link.href=url;link.download=`campusiq-analytics-${today()}.csv`;document.body.append(link);link.click();link.remove();setTimeout(()=>URL.revokeObjectURL(url),1000);toast(`Exported ${rows.length} visible enrollment records.`);},
 theme(){const theme=document.documentElement.dataset.theme==='dark'?'light':'dark';document.documentElement.dataset.theme=theme;try{localStorage.setItem('campusiq-theme',theme);}catch(_){}toast(`${theme==='dark'?'Dark':'Light'} mode enabled.`);},
 search(){modal('Find your next step',`<label class="search-field">Search pages and your classes<input id="workspace-search" type="search" placeholder="Try planner, analytics, or a course…" autocomplete="off"></label><div id="search-results">${searchResults('')}</div><small>Use Tab to move between results and Enter to open. Esc closes search.</small>`);$('#workspace-search').focus();}
});
function searchResults(query){
 const q=query.toLowerCase().trim();
 const pages=Object.entries(names).filter(([key,label])=>(admin()||!['people','catalog'].includes(key))&&label.toLowerCase().includes(q));
 const courses=(state.cache.offerings||[]).filter(o=>`${o.code} ${o.course}`.toLowerCase().includes(q));
 return pages.map(([id,label])=>`<button class="search-result" data-action="tab" data-id="${id}">${icon('grid')}<span>${esc(label)}</span><small>Page</small></button>`).join('')+courses.map(o=>`<button class="search-result" data-action="search-course" data-id="${o.id}">${icon('book')}<span>${esc(o.course)}<small>${esc(o.code)} · ${esc(o.section)}</small></span><small>Class</small></button>`).join('')||empty('No matches','Try a page name or course code.');
}
actions['search-course']=async id=>{closeModal();await actions['class-open'](id);};
document.addEventListener('input',event=>{if(event.target.id==='workspace-search')$('#search-results').innerHTML=searchResults(event.target.value);});
document.addEventListener('keydown',event=>{if(state.user&&(event.ctrlKey||event.metaKey)&&event.key.toLowerCase()==='k'){event.preventDefault();actions.search();}});
