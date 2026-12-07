"""Daily theater economics in consistent currency units."""
import math
import unittest

def theater_day(capacity, baseline_demand, ticket_price, reference_price,
                regional_fit=1, elasticity=1.2, concession_spend=0,
                concession_margin=.6, parking_fee=0, parking_fraction=0,
                fixed_cost=0, variable_cost=0, maintenance=0, producer_share=.5):
    values=locals().copy()
    if any(not math.isfinite(v) or v<0 for v in values.values()) or reference_price<=0 or ticket_price<=0:
        raise ValueError("Invalid inputs")
    if any(v>1 for v in (concession_margin,parking_fraction,producer_share)):
        raise ValueError("Invalid fraction")
    admissions=min(capacity,baseline_demand*regional_fit*(ticket_price/reference_price)**(-elasticity))
    gross=admissions*ticket_price
    ticket_income=gross*(1-producer_share)
    concessions=admissions*concession_spend
    parking=admissions*parking_fraction*parking_fee
    expenses=fixed_cost+maintenance+admissions*variable_cost+concessions*(1-concession_margin)
    revenue=ticket_income+concessions+parking
    return dict(admissions=admissions,occupancy=admissions/capacity if capacity else 0,
                gross_tickets=gross,producer_revenue=gross*producer_share,
                theater_revenue=revenue,concessions=concessions,parking=parking,
                expenses=expenses,profit=revenue-expenses)

class Tests(unittest.TestCase):
    def test_price(self):
        self.assertLess(theater_day(100,80,20,10)["admissions"],80)
    def test_costs(self):
        r=theater_day(100,80,10,10,concession_spend=5,fixed_cost=100)
        self.assertAlmostEqual(r["profit"],540)
    def test_region(self):
        self.assertEqual(theater_day(100,80,10,10,regional_fit=.5)["admissions"],40)
if __name__=="__main__":
    unittest.main()
