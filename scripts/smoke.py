#!/usr/bin/env python3
"""Real HTTP acceptance test. Creates records: use only a disposable test database."""
import argparse
import datetime as dt
import json
import os
import time
import urllib.error
import urllib.request
import uuid

class UnexpectedStatus(AssertionError):
    def __init__(self, message, status):
        super().__init__(message)
        self.status = status

class Client:
    def __init__(self,base):
        self.base=base.rstrip('/')
        self.opener=urllib.request.build_opener(urllib.request.ProxyHandler({}))
        self.checks=0
    def request(self,path,method='GET',body=None,token=None,status=200):
        headers={'Accept':'application/json'}
        if token: headers['Authorization']='Bearer '+token
        if body is not None: headers['Content-Type']='application/json'
        request=urllib.request.Request(self.base+path,headers=headers,method=method,data=None if body is None else json.dumps(body).encode())
        try:
            response=self.opener.open(request,timeout=15)
        except urllib.error.HTTPError as exc:
            response=exc
        raw=response.read()
        result=json.loads(raw) if raw else None
        if response.status!=status:
            raise UnexpectedStatus(f'{method} {path}: expected {status}, got {response.status}; {result}', response.status)
        self.checks+=1
        return result
    def login(self,email,password):
        return self.request('/api/auth/login','POST',{'email':email,'password':password})['accessToken']

def run(args):
    client=Client(args.base_url)
    for attempt in range(90):
        try:
            client.request('/actuator/health'); break
        except (OSError,AssertionError):
            if attempt==89: raise
            time.sleep(1)
    # The health endpoint can become available before ApplicationRunner commits
    # the bootstrap account. Retry only startup authentication, below the login
    # limiter's ten-attempt threshold; incorrect credentials still fail.
    for attempt in range(5):
        try:
            admin=client.login(args.admin_email,args.admin_password)
            break
        except UnexpectedStatus as exc:
            if exc.status != 401 or attempt == 4:
                raise
            time.sleep(2)
    suffix=uuid.uuid4().hex[:8].upper()
    password='Smoke-Test-Password-2026!'
    d=client.request('/api/admin/departments','POST',{'code':'T'+suffix,'name':'Smoke test department'},admin,201)
    actors={}
    for name,role in [('teacher','FACULTY'),('otherteacher','FACULTY'),('student','STUDENT'),('peer','STUDENT')]:
        email=f'{name}.{suffix.lower()}@smoke.test'
        u=client.request('/api/admin/users','POST',{'name':name,'email':email,'password':password,'role':role,'departmentId':d['id'],'identifier':name+'-'+suffix},admin,201)
        actors[name]={'user':u,'token':client.login(email,password),'email':email}
    faculty=client.request('/api/admin/faculty',token=admin)
    students=client.request('/api/admin/students',token=admin)
    fid=next(f['id'] for f in faculty if f['userId']==actors['teacher']['user']['id'])
    student_id=next(s['id'] for s in students if s['userId']==actors['student']['user']['id'])
    peer_id=next(s['id'] for s in students if s['userId']==actors['peer']['user']['id'])
    teacher,other,student,peer=[actors[x]['token'] for x in ('teacher','otherteacher','student','peer')]
    course=client.request('/api/admin/courses','POST',{'code':'C'+suffix,'name':'API Acceptance','credits':3,'departmentId':d['id']},admin,201)
    offerings=[]
    for section in ['A','B']:
        offerings.append(client.request('/api/admin/offerings','POST',{'courseId':course['id'],'facultyId':fid,'term':'SMOKE','section':section},admin,201))
    oid=offerings[0]['id']
    e=client.request(f'/api/admin/offerings/{oid}/enrollments','POST',{'studentId':student_id},admin,201)
    ep=client.request(f'/api/admin/offerings/{oid}/enrollments','POST',{'studentId':peer_id},admin,201)
    wrong=client.request(f"/api/admin/offerings/{offerings[1]['id']}/enrollments",'POST',{'studentId':student_id},admin,201)
    client.request(f'/api/admin/offerings/{oid}/enrollments','POST',{'studentId':student_id},admin,409)
    client.request('/api/admin/users',token=student,status=403)
    client.request(f'/api/offerings/{oid}/enrollments',token=other,status=403)
    assert len(client.request(f'/api/offerings/{oid}/enrollments',token=student))==1
    client.request(f"/api/enrollments/{ep['id']}/academic",token=student,status=403)
    client.request(f"/api/insights/{ep['id']}",token=student,status=403)
    today=dt.datetime.now(dt.timezone.utc).date().isoformat()
    session=client.request(f'/api/offerings/{oid}/sessions','POST',{'sessionDate':today,'period':1},teacher,201)
    path=f"/api/sessions/{session['id']}/attendance"
    mark={'marks':[{'enrollmentId':e['id'],'status':'PRESENT'}]}
    client.request(path,'PUT',mark,teacher,204)
    client.request(path,'PUT',{'marks':[{'enrollmentId':e['id'],'status':'ABSENT'},{'enrollmentId':wrong['id'],'status':'PRESENT'}]},teacher,400)
    assert client.request(path,token=teacher)[0]['status']=='PRESENT','Attendance batch was not rolled back atomically'
    client.request(path,'PUT',mark,teacher,204)
    assert len(client.request(path,token=teacher))==1
    client.request(path,'PUT',mark,student,403)
    assignment=client.request(f'/api/offerings/{oid}/assignments','POST',{'title':'HTTP acceptance task','description':'Describe your design.','dueDate':today,'maxScore':100},teacher,201)
    aid=assignment['id']
    sub=client.request(f'/api/assignments/{aid}/submission','PUT',{'content':'I used composition and DTO validation.'},student)
    assert client.request(f'/api/assignments/{aid}/submissions',token=peer)==[]
    sid=sub['id']; grade={'score':88,'feedback':'Clear explanation','version':sub['version']}
    client.request(f'/api/submissions/{sid}/grade','PUT',grade,other,403)
    client.request(f'/api/submissions/{sid}/grade','PUT',{**grade,'score':101},teacher,400)
    client.request(f'/api/submissions/{sid}/grade','PUT',grade,teacher)
    client.request(f'/api/submissions/{sid}/grade','PUT',grade,teacher,409)
    client.request(f'/api/assignments/{aid}/submission','PUT',{'content':'Replace after grading'},student,400)
    client.request(f"/api/enrollments/{e['id']}/records",'PUT',{'assessment':'Midterm','score':85,'maxScore':100},teacher)
    detail=client.request(f"/api/enrollments/{e['id']}/academic",token=student)
    assert detail['records'][0]['score']==85 and detail['submissions'][0]['score']==88
    insight=client.request(f"/api/insights/{e['id']}",token=student)
    assert insight['attendancePercent']==100 and insight['academicPercent']==85
    # The normal MySQL profile has no model configured: never fabricate AI output.
    assert not insight['prediction']['available']
    report=client.request('/api/reports/academic',token=student)
    own_report=next(r for r in report if r['enrollmentId']==e['id'])
    assert own_report['attendancePercent']==100 and own_report['academicPercent']==85
    assert all(r['enrollmentId']!=ep['id'] for r in report)
    assert client.request('/api/reports/academic',token=other)==[]
    assert client.request('/api/reports/academic?role=ADMIN&userId=1',token=student)==report
    # Workspace features: private tasks, scoped notices and student-specific agenda.
    task=client.request('/api/workspace/tasks','POST',{'title':'Review API acceptance','dueDate':today,'priority':'HIGH','completed':False},student,201)
    task_path=f"/api/workspace/tasks/{task['id']}"
    update={k:task[k] for k in ('title','dueDate','priority','version')};update['completed']=True
    client.request(task_path,'PUT',update,peer,404)
    client.request(task_path,'PUT',update,admin,404)
    assert client.request(task_path,'PUT',update,student)['completed']
    client.request(task_path,'PUT',update,student,409)
    client.request(task_path,'DELETE',token=peer,status=404)
    client.request(task_path,'DELETE',token=student,status=204)
    notice={'title':'Class acceptance notice','body':'Synthetic test announcement.','offeringId':oid}
    client.request('/api/workspace/announcements','POST',notice,student,403)
    client.request('/api/workspace/announcements','POST',notice,other,403)
    posted=client.request('/api/workspace/announcements','POST',notice,teacher,201)
    nid=posted['id']
    assert any(n['id']==nid for n in client.request('/api/workspace/announcements',token=student))
    assert all(n['id']!=nid for n in client.request('/api/workspace/announcements',token=other))
    client.request(f'/api/workspace/announcements/{nid}/read','PUT',token=student,status=204)
    assert next(n for n in client.request('/api/workspace/announcements',token=student) if n['id']==nid)['read']
    assert not next(n for n in client.request('/api/workspace/announcements',token=peer) if n['id']==nid)['read']
    client.request(f'/api/workspace/announcements/{nid}/archive','PUT',token=peer,status=403)
    client.request(f'/api/workspace/announcements/{nid}/archive','PUT',token=teacher,status=204)
    assert all(n['id']!=nid for n in client.request('/api/workspace/announcements',token=student))
    agenda=client.request('/api/workspace/agenda',token=student)
    assert next(a for a in agenda if a['id']==aid)['status']=='GRADED'
    client.request('/api/auth/password','PUT',{'currentPassword':password,'newPassword':'Smoke-New-Password-2026!'},student,204)
    client.request('/api/auth/me',token=student,status=401)
    student=client.login(actors['student']['email'],'Smoke-New-Password-2026!')
    client.request('/api/auth/logout','POST',{},student,204)
    client.request('/api/auth/me',token=student,status=401)
    u=actors['peer']['user']
    client.request(f"/api/admin/users/{u['id']}",'PUT',{'name':u['name'],'active':False,'version':u['version']},admin)
    client.request('/api/auth/me',token=peer,status=401)
    client.request(f"/api/admin/courses/{course['id']}",'DELETE',token=admin,status=409)
    print(json.dumps({'status':'PASS','http_checks':client.checks,'database_workflows':'users, catalog, offerings, enrollment, attendance, assignments, grading, records, insights','security':'roles, ownership, atomic rollback, grade bounds, token revocation','run_id':suffix},indent=2))

if __name__=='__main__':
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--base-url',default='http://127.0.0.1:8080')
    parser.add_argument('--admin-email',default=os.getenv('BOOTSTRAP_ADMIN_EMAIL'))
    parser.add_argument('--admin-password',default=os.getenv('BOOTSTRAP_ADMIN_PASSWORD'))
    args=parser.parse_args()
    if not args.admin_email or not args.admin_password: parser.error('Supply admin credentials through arguments or BOOTSTRAP_ADMIN_* environment variables.')
    run(args)
