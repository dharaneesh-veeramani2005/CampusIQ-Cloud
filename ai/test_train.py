import tempfile
import unittest
from pathlib import Path
from generate_demo import generate
from train import load, split, fit, evaluate

class TrainingTests(unittest.TestCase):
    def test_student_disjoint_split_and_heldout_metrics(self):
        with tempfile.TemporaryDirectory() as d:
            path=Path(d)/'demo.csv'; generate(path)
            rows=load(path); train,test=split(rows+rows)
            self.assertFalse({r[0] for r in train}&{r[0] for r in test})
            bias,weights=fit(train,epochs=100)
            result=evaluate(test,bias,weights)
            self.assertGreaterEqual(result['brier_score'],0)
            self.assertLessEqual(result['brier_score'],1)
            self.assertEqual(sum(result['confusion_matrix'].values()),len(test))
    def test_rejects_invalid_data(self):
        with tempfile.TemporaryDirectory() as d:
            path=Path(d)/'bad.csv'
            path.write_text('student_id,attendance_percent,academic_percent,submission_rate,failed\nx,101,50,0.5,1\n')
            with self.assertRaises(ValueError): load(path)

if __name__=='__main__': unittest.main()
