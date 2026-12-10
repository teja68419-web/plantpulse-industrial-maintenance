import unittest
from risk_service import assess


def sample(t=48, v=400, b=1.5):
    return dict(temperature=t, voltage=v, vibration=b)


class RiskTests(unittest.TestCase):
    def test_insufficient(self):
        self.assertIsNone(assess(400, [sample()]*9)['score'])

    def test_stable(self):
        r = assess(400, [sample()]*30)
        self.assertEqual((r['score'],r['level'],r['driver']), (41,'LOW','Temperature'))

    def test_increasing_vibration(self):
        r = assess(400, [sample()]*25 + [sample(b=9)]*5)
        self.assertEqual((r['score'],r['level'],r['driver']), (100,'HIGH','Vibration'))

    def test_bad_input(self):
        with self.assertRaises(ValueError):
            assess(0, [])
        with self.assertRaises(ValueError):
            assess(400,[sample(t=float('nan'))])

if __name__ == '__main__':
    unittest.main()
