"""Reference relationship model for actors, directors and crew."""
import unittest

GRADES=((95,"A+",.15),(85,"A",.10),(75,"B+",.05),(60,"B",.02),(40,"C",0),(20,"D",0),(0,"F",0))
EVENTS={"birthday_gift":2,"timely_payment":2,"bonus":3,"successful_collaboration":4,
        "payment_delay":-5,"broken_contract":-15,"poor_treatment":-10,"excessive_delay":-3}

def grade(score):
    if not 0<=score<=100: raise ValueError("Invalid relationship")
    return next((label,discount) for threshold,label,discount in GRADES if score>=threshold)

def update(score,event,sensitivity=1):
    grade(score)
    if event not in EVENTS or not .5<=sensitivity<=1.5: raise ValueError("Invalid event")
    return min(100,max(0,score+EVENTS[event]*sensitivity))

def terms(score,market_fee,negotiation=0,advance_fraction=.3,award_premium=0):
    label,discount=grade(score)
    if market_fee<0 or award_premium<0 or not 0<=negotiation<=1 or not 0<=advance_fraction<=1:
        raise ValueError("Invalid terms")
    premium=.10 if label=="D" else 0
    fee=market_fee*(1+award_premium)*(1+premium-discount*negotiation)
    return dict(grade=label,fee=fee,max_discount=discount,
                advance=fee*advance_fraction*(1-discount*negotiation),
                scheduling_priority=score/100,may_refuse=label=="F")

class Tests(unittest.TestCase):
    def test_grades(self):
        self.assertEqual(grade(95),("A+",.15))
        self.assertEqual(grade(50),("C",0))
    def test_negotiation(self):
        self.assertEqual(terms(95,100,1)["fee"],85)
        self.assertEqual(terms(95,100,0)["fee"],100)
    def test_relationship(self):
        self.assertEqual(update(99,"bonus"),100)
        self.assertEqual(update(50,"broken_contract"),35)
if __name__=="__main__":
    unittest.main()
