"""Reference negotiation model; all money in studio currency."""
from dataclasses import dataclass, replace
import unittest

@dataclass(frozen=True)
class Offer:
    distributor: str
    territory: str
    fee: int
    advance: int
    release_day: int
    ceiling: int
    expiry: int

def counter(offer, requested_fee, day, relationship):
    if not 0<=relationship<=1 or requested_fee<0: raise ValueError("Invalid terms")
    if day>offer.expiry: return None
    limit=offer.fee+max(0,offer.ceiling-offer.fee)*(.5+.5*relationship)
    if requested_fee>limit: return None
    return replace(offer,fee=requested_fee,advance=min(offer.advance,requested_fee))

def bids(offers, territory, day, ready_day):
    return sorted([o for o in offers if o.territory==territory and day<=o.expiry and o.release_day>=ready_day and 0<=o.advance<=o.fee<=o.ceiling],key=lambda o:(-o.fee,-o.advance,o.release_day))

def payment_schedule(offer, signed_day):
    if signed_day>offer.expiry or signed_day>offer.release_day or not 0<=offer.advance<=offer.fee:
        raise ValueError("Invalid contract")
    return [(signed_day,offer.advance),(offer.release_day,offer.fee-offer.advance)]

def relationship_after(previous, fulfilled):
    if not 0<=previous<=1: raise ValueError("Invalid relationship")
    return min(1,max(0,previous+(.04 if fulfilled else -.12)))

class Tests(unittest.TestCase):
    def test_payment(self):
        o=Offer("A","USA",100,30,20,150,10)
        self.assertEqual(sum(v for _,v in payment_schedule(o,5)),100)
    def test_counter(self):
        o=Offer("A","USA",100,30,20,150,10)
        self.assertIsNone(counter(o,145,5,0))
        self.assertEqual(counter(o,145,5,1).fee,145)
    def test_dates(self):
        o=Offer("A","USA",100,30,20,150,10)
        self.assertEqual(bids([o],"USA",5,21),[])
if __name__=="__main__":
    unittest.main()
