#!/usr/bin/env python3
"""Create synthetic observations for testing the pipeline, never real evaluation."""
import csv
import random
from pathlib import Path
from train import sigmoid

def generate(path):
    rng=random.Random(23)
    with Path(path).open('w',newline='') as stream:
        writer=csv.writer(stream)
        writer.writerow(['student_id','attendance_percent','academic_percent','submission_rate','failed'])
        for n in range(1200):
            attendance=rng.uniform(25,100)
            academic=rng.uniform(20,100)
            submissions=rng.uniform(0,1)
            chance=sigmoid(6-3*attendance/100-5*academic/100-2*submissions)
            writer.writerow([f'SYNTHETIC-{n:04}',round(attendance,3),round(academic,3),round(submissions,5),int(rng.random()<chance)])

if __name__=='__main__':
    import argparse
    parser=argparse.ArgumentParser();parser.add_argument('output');args=parser.parse_args()
    generate(args.output)
