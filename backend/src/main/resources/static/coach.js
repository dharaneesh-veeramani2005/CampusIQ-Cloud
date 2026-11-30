'use strict';
// Inference runs on the Java server. Academic data is never sent to an external AI provider.
let coachEnrollment=null;
const coachPoints=value=>value==null?'Not comparable':`${value>0?'+':''}${value.toFixed(1)} percentage points`;
const coachModel=p=>`<div class="row spread wrap">${badge('LOGISTIC REGRESSION','blue')}${badge(p.provenance.replaceAll('_',' '),'gray')}</div><p class="coach-disclaimer">${esc(p.message)}</p>`;
views.coach=async()=>{
    const records=await api('/insights');
    if(!records.length)return heading('AI learning coach','Explore academic patterns with an explainable model.')+empty('No enrollments to explore','Your administrator can assign a class first.');
    if(!records.some(r=>r.enrollmentId===coachEnrollment))coachEnrollment=records[0].enrollmentId;
    const report=await api(`/ai/coach/${coachEnrollment}`),i=report.current;
    return heading('AI learning coach','Understand the model. Explore a possible next step.')+
        `<section class="coach-intro"><div class="coach-symbol">${icon('spark')}</div><div><h2>A clearer picture of academic progress</h2><p>Machine-learning predictions, transparent input comparisons, and a space to try your own scenarios.</p></div></section>`+
        `<div class="toolbar">${select(student()?'Your course':'Student and course','coachEnrollment',options(records,'enrollmentId',r=>`${r.student} · ${r.course}`,coachEnrollment),'data-coach-choice="true"')}</div>`+
        `<div class="notice amber">This is an advisory demonstration, not a grading or disciplinary tool. Synthetic-demo probabilities are illustrative and are not validated estimates of a real student's outcome.</div>`+
        `<div class="coach-layout"><section class="panel"><div class="panel-head"><h2>Current model estimate</h2>${icon('spark')}</div>${coachModel(i.prediction)}<div class="coach-probability">${i.prediction.available?percent(i.prediction.failureProbability*100):'Not available'}</div><p class="muted">${i.prediction.available?'Estimated failure probability from recorded inputs':'Record all three inputs and configure a model to see a baseline.'}</p><div class="mini-metrics"><div><strong>${percent(i.attendancePercent)}</strong><small>Attendance</small></div><div><strong>${percent(i.academicPercent)}</strong><small>Assessments</small></div><div><strong>${percent(i.submissionRate==null?null:i.submissionRate*100)}</strong><small>Past-due submitted</small></div></div><small>${esc(i.student)} · ${esc(i.course)}</small></section>`+
        `<section class="panel"><div class="panel-head"><div><h2>What if things change?</h2><small>Enter hypothetical percentages, then compare.</small></div>${icon('chart')}</div><form data-form="coach-simulation" data-id="${i.enrollmentId}"><div class="coach-inputs">${input('Attendance target (%)','attendancePercent',i.attendancePercent==null?'':i.attendancePercent.toFixed(1),'number','min="0" max="100" step="0.1"')}${input('Assessment target (%)','academicPercent',i.academicPercent==null?'':i.academicPercent.toFixed(1),'number','min="0" max="100" step="0.1"')}${input('Submission target (%)','submissionPercent',i.submissionRate==null?'':(i.submissionRate*100).toFixed(1),'number','min="0" max="100" step="0.1"')}</div><div class="row wrap"><button type="submit" class="btn">Run AI simulation</button>${button('Reset inputs','coach-reset','','ghost')}</div><p class="coach-disclaimer">A simulation does not update academic records. Missing values start blank; any values you enter are hypothetical.</p></form><div id="coach-result" aria-live="polite"></div></section></div>`+
        `<section class="panel coach-section"><div class="panel-head"><div><h2>Explore one input at a time</h2><small>Difference from the current model estimate</small></div></div>${report.sensitivities.length?table(['Input','Recorded','Comparison target','Model probability change'],report.sensitivities.map(s=>[esc(s.feature),percent(s.currentValue),percent(s.comparisonValue),esc(coachPoints(s.probabilityChangePoints))])):empty('More data needed','Input comparisons appear when a baseline prediction is available.')}<p class="coach-disclaimer">${esc(report.explanation)}</p></section>`+
        `<section class="panel coach-section"><div class="panel-head"><h2>Your next steps</h2>${badge('RULE-BASED GUIDANCE','gray')}</div><ul class="tips">${i.recommendations.map(r=>`<li>${esc(r)}</li>`).join('')}</ul><p class="coach-disclaimer">These planning suggestions use transparent rules. They are separate from the trained model; no generative chatbot or external AI service is used.</p></section>`;
};
actions['coach-reset']=async()=>{await refresh();};
async function simulateCoach(form) {
    const data=Object.fromEntries(new FormData(form));
    const body={attendancePercent:Number(data.attendancePercent),academicPercent:Number(data.academicPercent),submissionRate:Number(data.submissionPercent)/100};
    const generation=state.generation;
    const submittedFields=JSON.stringify(data);
    const result=await api(`/ai/coach/${form.dataset.id}/simulate`,{method:'POST',body});
    if(generation!==state.generation||state.tab!=='coach'||!form.isConnected||JSON.stringify(Object.fromEntries(new FormData(form)))!==submittedFields)return;
    const baseline=result.current.prediction,projected=result.projected;
    $('#coach-result').innerHTML=`<section class="coach-result"><h3>Hypothetical result</h3>${coachModel(projected)}<div class="coach-comparison"><div><small>Recorded inputs</small><strong>${baseline.available?percent(baseline.failureProbability*100):'No baseline'}</strong></div><div><small>Your scenario</small><strong>${projected.available?percent(projected.failureProbability*100):'Unavailable'}</strong></div></div><p><strong>${esc(coachPoints(result.probabilityChangePoints))}</strong>${result.probabilityChangePoints==null?'':' from the current model estimate.'}</p><p class="coach-disclaimer">${esc(result.explanation)}</p></section>`;
}
document.addEventListener('change',async event=>{
    if(!event.target.matches('[data-coach-choice]'))return;
    coachEnrollment=Number(event.target.value);await refresh();
});
document.addEventListener('input',event=>{
    if(event.target.closest('form[data-form="coach-simulation"]')&&$('#coach-result'))$('#coach-result').replaceChildren();
});
