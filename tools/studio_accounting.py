"""Double-entry reference ledger, amounts in lakh INR."""
from decimal import Decimal as D
import unittest

TYPES={"cash":"asset","equipment":"asset","receivables":"asset","depreciation":"contra_asset","loans":"liability","payables":"liability","capital":"equity","movie_revenue":"revenue","rental_revenue":"revenue","theater_revenue":"revenue","production":"expense","payroll":"expense","maintenance":"expense","interest":"expense","depreciation_expense":"expense","tax":"expense"}
class Ledger:
    def __init__(self):
        self.entries={}
    def post(self, id, year, lines, cash_category=None):
        lines=tuple((a,D(str(v))) for a,v in lines)
        if not lines or any(a not in TYPES or not v.is_finite() for a,v in lines) or sum(v for a,v in lines)!=0:
            raise ValueError("Unbalanced or invalid entry")
        if any(a=="cash" for a,v in lines) and cash_category not in ("operating","investing","financing"):
            raise ValueError("Cash category required")
        entry=(year,lines,cash_category)
        if id in self.entries:
            if self.entries[id]!=entry: raise ValueError("Conflicting transaction ID")
            return False
        self.entries[id]=entry
        return True
    def report(self,year):
        balances={a:D(0) for a in TYPES}
        revenue=expenses=tax=D(0)
        flows={a:D(0) for a in ("operating","investing","financing")}
        for y,lines,category in self.entries.values():
            if y>year: continue
            for a,v in lines:
                balances[a]+=v
                if y!=year: continue
                if TYPES[a]=="revenue": revenue-=v
                if TYPES[a]=="expense":
                    if a=="tax": tax+=v
                    else: expenses+=v
                if a=="cash": flows[category]+=v
        assets=sum(v for a,v in balances.items() if TYPES[a] in ("asset","contra_asset"))
        liabilities=-sum(v for a,v in balances.items() if TYPES[a]=="liability")
        return dict(cash=balances["cash"],assets=assets,liabilities=liabilities,net_worth=assets-liabilities,revenue=revenue,expenses=expenses,pretax_profit=revenue-expenses,tax=tax,net_profit=revenue-expenses-tax,cash_flow=flows,opening_cash=balances["cash"]-sum(flows.values()))
    def settle_tax(self,year,rate=".25"):
        from studio_obligations import annual_tax
        if any(y>year for y,_,_ in self.entries.values()): raise ValueError("Close years in order")
        losses=D(0)
        for y in sorted({y for y,_,_ in self.entries.values()}|{year}):
            r=self.report(y)
            result=annual_tax(r["revenue"],r["expenses"],losses,rate)
            losses=result["loss_carryforward"]
            if y==year:
                tax=result["tax"]
                self.post("tax:"+str(year),year,[("tax",tax),("payables",-tax)])
                return tax

class Tests(unittest.TestCase):
    def test_statements(self):
        l=Ledger()
        l.post("capital",1,[("cash",100),("capital",-100)],"financing")
        l.post("loan",1,[("cash",50),("loans",-50)],"financing")
        l.post("asset",1,[("equipment",60),("cash",-60)],"investing")
        l.post("sale",1,[("cash",80),("movie_revenue",-80)],"operating")
        l.post("cost",1,[("production",30),("cash",-30)],"operating")
        l.post("repay",1,[("loans",10),("cash",-10)],"financing")
        l.post("dep",1,[("depreciation_expense",5),("depreciation",-5)])
        r=l.report(1)
        self.assertEqual(r["cash"],130)
        self.assertEqual(r["pretax_profit"],45)
        self.assertEqual(r["net_worth"],145)
        self.assertEqual(l.settle_tax(1),D("11.25"))
        self.assertEqual(l.settle_tax(1),D("11.25"))
        self.assertEqual(l.report(1)["net_profit"],D("33.75"))
if __name__=="__main__":
    unittest.main()
