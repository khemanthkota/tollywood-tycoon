"""Reference integration; each expense line replaces its original quote."""
from talent_relationships import terms
from producer_credibility import benefits
import unittest

def quote(lines, reputation, financing, ott_quote=0, distribution_quote=0):
    artistic,commercial,financial,relationships=reputation
    b=benefits(artistic,commercial,financial,relationships,
        financing["base_rate"],financing["base_limit"],financing["debt"],1,ott_quote,distribution_quote)
    seen=set()
    result=[]
    for line in lines:
        key=line["id"]
        if key in seen: raise ValueError("Duplicate budget line")
        seen.add(key)
        original=line["amount"]
        if original<0: raise ValueError("Negative expense")
        kind=line["kind"]
        if kind=="talent":
            t=terms(line["relationship"],original,line.get("negotiation",0),award_premium=line.get("award_premium",0))
            amount=t["fee"]
            advance=t["advance"]
            may_refuse=t["may_refuse"]
        elif kind=="supplier":
            amount=original*b["supplier_quote"]
            advance=0
            may_refuse=False
        elif kind=="fixed":
            amount=original
            advance=0
            may_refuse=False
        else: raise ValueError("Unknown expense type")
        result.append(dict(id=key,original=original,amount=amount,advance=advance,may_refuse=may_refuse))
    baseline=sum(r["original"] for r in result)
    total=sum(r["amount"] for r in result)
    return dict(lines=result,baseline=baseline,budget=total,savings=baseline-total,
        advances=sum(r["advance"] for r in result),financing=b,
        unsigned_offers=dict(ott=b["ott_offer"],distribution=b["distribution_offer"]))

class Tests(unittest.TestCase):
    def test_budget(self):
        r=quote([dict(id="a",kind="talent",amount=100,relationship=95,negotiation=1),
                 dict(id="b",kind="supplier",amount=100)],(1,1,1,1),dict(base_rate=.12,base_limit=100,debt=0))
        self.assertAlmostEqual(r["budget"],170)
        self.assertAlmostEqual(r["savings"],30)
        self.assertLess(r["advances"],r["budget"])
    def test_unsigned(self):
        r=quote([], (1,1,1,1),dict(base_rate=.12,base_limit=100,debt=0),100,100)
        self.assertEqual(r["budget"],0)
        self.assertAlmostEqual(r["unsigned_offers"]["ott"],125)
if __name__=="__main__":
    unittest.main()
