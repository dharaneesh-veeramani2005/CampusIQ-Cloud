#!/usr/bin/env python3
"""Train an interpretable logistic model. Standard library only; never uploads records."""
import argparse
import csv
import hashlib
import json
import math
import random
from pathlib import Path

FEATURES = ('attendance_percent', 'academic_percent', 'submission_rate')

def sigmoid(z):
    return 1.0 / (1.0 + math.exp(-max(-40.0, min(40.0, z))))

def load(path):
    rows = []
    with Path(path).open(newline='', encoding='utf-8') as stream:
        for n, row in enumerate(csv.DictReader(stream), 2):
            try:
                student = row['student_id'].strip()
                x = [float(row[key]) for key in FEATURES]
                label = int(row['failed'])
                if not student or label not in (0, 1) or any(not math.isfinite(v) for v in x):
                    raise ValueError('missing identifier or invalid outcome/features')
                if not (0 <= x[0] <= 100 and 0 <= x[1] <= 100 and 0 <= x[2] <= 1):
                    raise ValueError('feature outside valid range')
                rows.append((student, [x[0]/100, x[1]/100, x[2]], label))
            except (KeyError, ValueError) as exc:
                raise ValueError(f'Invalid CSV row {n}: {exc}') from exc
    if len(rows) < 100:
        raise ValueError('Provide at least 100 historical observations; this is a minimum guard, not evidence of adequacy.')
    return rows

def split(rows, seed=42):
    ids = sorted({r[0] for r in rows})
    if len(ids) < 50:
        raise ValueError('Provide at least 50 distinct students.')
    random.Random(seed).shuffle(ids)
    test_ids = set(ids[:max(1, len(ids)//5)])
    train = [r for r in rows if r[0] not in test_ids]
    test = [r for r in rows if r[0] in test_ids]
    for part in (train, test):
        if {r[2] for r in part} != {0, 1}:
            raise ValueError('Both outcomes must occur in each student-disjoint split.')
    return train, test

def fit(rows, epochs=3000):
    weights = [0.0, 0.0, 0.0]
    intercept = 0.0
    for _ in range(epochs):
        gradients = [0.0]*3
        bias = 0.0
        for _, x, y in rows:
            error = sigmoid(intercept+sum(w*v for w,v in zip(weights,x)))-y
            bias += error
            for k in range(3):
                gradients[k] += error*x[k]
        intercept -= .3*bias/len(rows)
        for k in range(3):
            weights[k] -= .3*(gradients[k]/len(rows)+.001*weights[k])
    return intercept, weights

def evaluate(rows, intercept, weights):
    probs = [sigmoid(intercept+sum(w*v for w,v in zip(weights,x))) for _,x,_ in rows]
    actual = [y for _,_,y in rows]
    tp=sum(p>=.5 and y==1 for p,y in zip(probs,actual))
    fp=sum(p>=.5 and y==0 for p,y in zip(probs,actual))
    fn=sum(p<.5 and y==1 for p,y in zip(probs,actual))
    tn=len(rows)-tp-fp-fn
    return {'rows':len(rows),'accuracy':(tp+tn)/len(rows),
            'majority_baseline_accuracy':max(sum(actual),len(rows)-sum(actual))/len(rows),
            'precision':tp/(tp+fp) if tp+fp else None,'recall':tp/(tp+fn) if tp+fn else None,
            'brier_score':sum((p-y)**2 for p,y in zip(probs,actual))/len(rows),
            'confusion_matrix':{'tp':tp,'fp':fp,'fn':fn,'tn':tn}}

def train(path, output, provenance):
    rows=load(path)
    training, test=split(rows)
    bias, weights=fit(training)
    out=Path(output); out.mkdir(parents=True,exist_ok=True)
    report={'provenance':provenance,'data_sha256':hashlib.sha256(Path(path).read_bytes()).hexdigest(),
            'features':list(FEATURES),'split':'80/20 by student_id, random seed 42',
            'training_rows':len(training),'holdout':evaluate(test,bias,weights),
            'limitations':['Random student split is not prospective validation.',
                'Validate temporal leakage, subgroup error rates and calibration before real use.',
                'Synthetic results do not measure performance on real students.',
                'All features must precede the outcome and use the documented snapshot definition.']}
    (out/'metrics.json').write_text(json.dumps(report,indent=2)+'\n')
    (out/'model.properties').write_text('schema=1\nprovenance='+provenance+'\nfeatures='+','.join(FEATURES)+
        '\nintercept='+str(bias)+'\nweights='+','.join(map(str,weights))+'\ntraining_rows='+str(len(training))+'\n')
    print(json.dumps(report,indent=2))

if __name__=='__main__':
    parser=argparse.ArgumentParser()
    parser.add_argument('--input',required=True)
    parser.add_argument('--output',required=True)
    parser.add_argument('--provenance',choices=['SYNTHETIC_DEMO','HISTORICAL_UNVALIDATED'],required=True)
    args=parser.parse_args()
    train(args.input,args.output,args.provenance)
