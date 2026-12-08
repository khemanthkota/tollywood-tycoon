"""Reference credibility benefits; rates and limits are provisional game parameters."""
import unittest

def benefits(artistic, commercial, financial, relationships, base_rate, base_limit, debt, supplier_quote, ott_quote, distribution_quote):
    if not all(0<=x<=1 for x in (artistic,commercial,financial,relationships)):
        raise ValueError("Invalid reputation")
    if min(base_rate,base_limit,debt,supplier_quote,ott_quote,distribution_quote)<0:
        raise ValueError("Invalid financial inputs")
    limit=base_limit*(.5+financial)
    return dict(annual_rate=base_rate*(1-.25*financial),
        borrowing_limit=limit,available_credit=max(0,limit-debt),
        supplier_quote=supplier_quote*(1-.15*relationships),
        ott_offer=ott_quote*(1+.10*artistic+.15*commercial),
        distribution_offer=distribution_quote*(1+.05*artistic+.15*commercial),
        anticipation_multiplier=1+.10*artistic+.20*commercial)

class Tests(unittest.TestCase):
    def test_independence(self):
        a=benefits(0,0,0,0,.1,100,0,100,100,100)
        b=benefits(1,0,0,0,.1,100,0,100,100,100)
        self.assertEqual(a["annual_rate"],b["annual_rate"])
        self.assertGreater(b["ott_offer"],a["ott_offer"])
    def test_credit(self):
        r=benefits(0,0,1,0,.1,100,160,100,100,100)
        self.assertEqual(r["available_credit"],0)
        self.assertAlmostEqual(r["annual_rate"],.075)
if __name__=="__main__":
    unittest.main()
