"""Configurable market targets, not real-world cinema counts."""
REGIONS = {
    "Andhra Pradesh": (20,400), "Telangana": (15,300),
    "Tamil Nadu": (15,300), "Karnataka": (10,200),
    "Kerala": (10,150), "Rest of India": (30,650),
    "USA": (40,200), "Canada": (10,50), "UK & Europe": (25,100),
    "Australia & New Zealand": (10,50), "Middle East": (15,100),
    "Rest of world": (20,100)
}
INDUSTRIES = ("Tollywood","Bollywood","Hollywood","Kollywood","Mollywood","Sandalwood")

def market_cards(cities, country=None, search="", budget=None, genre=None):
    """City records supplied by catalog; monetary fields in common game currency."""
    cards=[]
    for c in cities:
        if country and c["country"]!=country: continue
        if search.casefold() not in (c["name"]+" "+c["country"]+" "+c["region"]).casefold(): continue
        if budget is not None and c["investment_cost"]>budget: continue
        demand=c["demand"]
        fit=c.get("genre_preferences",{}).get(genre,1)
        capacity=c["capacity"]
        unmet=max(0,demand-capacity)
        cards.append(dict(c,genre_fit=fit,unserved_demand=unmet,
                          occupancy=min(1,demand/capacity) if capacity else 0,
                          opportunity=unmet*fit/max(1,c["investment_cost"])))
    return sorted(cards,key=lambda c:-c["opportunity"])

def overseas_receipts(local_gross, exchange_rate, producer_share, localization_cost=0, marketing_cost=0):
    if min(local_gross,localization_cost,marketing_cost)<0 or exchange_rate<=0 or not 0<=producer_share<=1:
        raise ValueError("Invalid release terms")
    gross=local_gross*exchange_rate
    return dict(worldwide_gross_contribution=gross,producer_receipts=gross*producer_share,
                net_contribution=gross*producer_share-localization_cost-marketing_cost)

if __name__=="__main__":
    assert sum(v[0] for v in REGIONS.values())==220
    assert sum(v[1] for v in REGIONS.values())==2600
    assert overseas_receipts(100,80,.5,100)["net_contribution"]==3900
