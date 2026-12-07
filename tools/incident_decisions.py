"""Reference incident decision model; dataset mapping pending."""
from dataclasses import dataclass
import unittest

@dataclass(frozen=True)
class Option:
    cost: int
    delay_days: int
    residual_quality_loss: float
    resolves_safety: bool = False

def resolve(importance, safety_critical, option):
    if not 0<=importance<=1 or not 0<=option.residual_quality_loss<=1 or option.cost<0 or option.delay_days<0:
        raise ValueError("Invalid decision inputs")
    if safety_critical and not option.resolves_safety:
        return {"allowed":False,"production_paused":True}
    return {"allowed":True,"production_paused":False,"extra_cost":option.cost,
            "delay_days":option.delay_days,"quality_loss":importance*option.residual_quality_loss}

class Tests(unittest.TestCase):
    def test_story_relevance(self):
        o=Option(0,0,.2)
        self.assertLess(resolve(.05,False,o)["quality_loss"],resolve(.8,False,o)["quality_loss"])
    def test_safety(self):
        self.assertFalse(resolve(.05,True,Option(0,0,0))["allowed"])
        self.assertTrue(resolve(.05,True,Option(10,2,0,True))["allowed"])
if __name__=="__main__":
    unittest.main()
