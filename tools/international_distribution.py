"""Reference overseas distribution model; amounts converted to studio currency."""
import math
import unittest

def settle(territory, mode, gross_local, exchange_rate, exhibitor_share=.5,
           distributor_share=.2, rights_fee=0, marketing=0, localization=0):
    vals=(gross_local,exchange_rate,exhibitor_share,distributor_share,rights_fee,marketing,localization)
    if any(not math.isfinite(x) or x<0 for x in vals) or exchange_rate<=0 or max(exhibitor_share,distributor_share)>1:
        raise ValueError("Invalid terms")
    gross=gross_local*exchange_rate
    rentals=gross*(1-exhibitor_share)
    if mode=="rights_sale": receipts=rights_fee
    elif mode=="independent": receipts=rentals
    elif mode=="revenue_share": receipts=rentals*(1-distributor_share)
    else: raise ValueError("Unknown distribution mode")
    return dict(territory=territory,mode=mode,gross=gross,receipts=receipts,
                expenses=marketing+localization,net=receipts-marketing-localization)

def worldwide(domestic_gross, domestic_receipts, territories):
    rows=list(territories)
    if len({r["territory"] for r in rows})!=len(rows): raise ValueError("Duplicate territory")
    return dict(worldwide_gross=domestic_gross+sum(r["gross"] for r in rows),
                studio_receipts=domestic_receipts+sum(r["receipts"] for r in rows),
                overseas_net=sum(r["net"] for r in rows),territories=rows)

def compare_offers(territory, forecast_gross, exchange_rate, offers):
    return sorted([settle(territory, gross_local=forecast_gross,exchange_rate=exchange_rate,**o)
                   for o in offers],key=lambda r:-r["net"])

class Tests(unittest.TestCase):
    def test_rights(self):
        self.assertEqual(settle("USA","rights_sale",100,80,rights_fee=1000)["receipts"],1000)
    def test_share(self):
        self.assertEqual(settle("USA","revenue_share",100,80)["receipts"],3200)
    def test_worldwide(self):
        r=settle("USA","independent",100,80)
        self.assertEqual(worldwide(1000,500,[r])["worldwide_gross"],9000)
if __name__=="__main__":
    unittest.main()
