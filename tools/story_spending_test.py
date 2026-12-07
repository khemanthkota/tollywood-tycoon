"""Synthetic fixtures; replace with actual story dataset before calibration."""
from common_movie_economics import movie_result
import unittest
GENRES={
"action":[("stunts",.35),("vfx",.30),("acting",.20),("music",.15)],
"family":[("stunts",.02),("vfx",.03),("acting",.65),("music",.30)],
"romance":[("stunts",.02),("vfx",.03),("acting",.50),("music",.45)],
"historical":[("sets",.35),("costumes",.25),("acting",.25),("vfx",.15)],
"thriller":[("editing",.35),("acting",.35),("music",.20),("vfx",.10)]}
def compare(requirements,budget,seed):
    # Same total spend, talent and market; only allocation changes.
    total=sum(w for _,w in requirements)
    if total<=0 or budget<=0: raise ValueError("Invalid requirements")
    equal=[(w,100,budget/len(requirements),.9) for _,w in requirements]
    targeted=[(w,100,budget*w/total,.9) for _,w in requirements]
    args=(.85,3000,.8,.3,50,seed)
    return movie_result(equal,*args),movie_result(targeted,*args)
class Tests(unittest.TestCase):
    def test_family(self):
        a,b=compare(GENRES["family"],200,1)
        self.assertAlmostEqual(a["cost"],b["cost"])
        self.assertGreater(b["quality"],a["quality"])
    def test_equal_budget(self):
        for req in GENRES.values():
            a,b=compare(req,400,1)
            self.assertAlmostEqual(a["cost"],b["cost"])
if __name__=="__main__":
    unittest.main()
