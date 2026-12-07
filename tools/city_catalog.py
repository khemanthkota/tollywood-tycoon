"""Synthetic game economics, real city names; not actual cinema statistics."""
from global_market import REGIONS
import random

CATALOG = {
"Andhra Pradesh":"Visakhapatnam,Vijayawada,Guntur,Tirupati,Nellore,Kurnool,Kadapa,Anantapur,Rajahmundry,Kakinada,Eluru,Ongole,Srikakulam,Vizianagaram,Tenali,Chittoor,Madanapalle,Hindupur,Nandyal,Machilipatnam",
"Telangana":"Hyderabad,Warangal,Karimnagar,Nizamabad,Khammam,Ramagundam,Mahbubnagar,Nalgonda,Adilabad,Siddipet,Suryapet,Miryalaguda,Jagtial,Mancherial,Kothagudem",
"Tamil Nadu":"Chennai,Coimbatore,Madurai,Tiruchirappalli,Salem,Tirunelveli,Erode,Vellore,Thoothukudi,Thanjavur,Dindigul,Karur,Hosur,Nagercoil,Tiruppur",
"Karnataka":"Bengaluru,Mysuru,Mangaluru,Hubballi,Belagavi,Kalaburagi,Davanagere,Shivamogga,Udupi,Ballari",
"Kerala":"Kochi,Thiruvananthapuram,Kozhikode,Thrissur,Kollam,Alappuzha,Kannur,Palakkad,Kottayam,Malappuram",
"Rest of India":"Mumbai,Delhi,Pune,Kolkata,Ahmedabad,Surat,Jaipur,Lucknow,Kanpur,Patna,Indore,Bhopal,Nagpur,Nashik,Vadodara,Rajkot,Chandigarh,Ludhiana,Amritsar,Agra,Varanasi,Prayagraj,Ranchi,Jamshedpur,Bhubaneswar,Cuttack,Guwahati,Raipur,Dehradun,Panaji",
"USA":"New York,Los Angeles,Chicago,Houston,Dallas,Austin,San Antonio,Seattle,San Francisco,San Jose,San Diego,Phoenix,Denver,Boston,Atlanta,Miami,Orlando,Tampa,Detroit,Minneapolis,St Louis,Kansas City,Indianapolis,Columbus,Cincinnati,Cleveland,Pittsburgh,Philadelphia,Baltimore,Washington,Charlotte,Raleigh,Nashville,Memphis,New Orleans,Portland,Sacramento,Las Vegas,Salt Lake City,Omaha",
"Canada":"Toronto,Vancouver,Montreal,Calgary,Edmonton,Ottawa,Winnipeg,Mississauga,Brampton,Halifax",
"UK & Europe":"London,Birmingham,Manchester,Leicester,Glasgow,Edinburgh,Leeds,Bristol,Paris,Lyon,Berlin,Frankfurt,Munich,Hamburg,Amsterdam,Rotterdam,Brussels,Dublin,Madrid,Barcelona,Rome,Milan,Zurich,Stockholm,Copenhagen",
"Australia & New Zealand":"Sydney,Melbourne,Brisbane,Perth,Adelaide,Canberra,Gold Coast,Auckland,Wellington,Christchurch",
"Middle East":"Dubai,Abu Dhabi,Sharjah,Ajman,Ras Al Khaimah,Doha,Muscat,Manama,Kuwait City,Riyadh,Jeddah,Dammam,Al Khobar,Amman,Beirut",
"Rest of world":"Singapore,Kuala Lumpur,Penang,Johor Bahru,Bangkok,Jakarta,Manila,Hong Kong,Taipei,Tokyo,Osaka,Seoul,Colombo,Kathmandu,Dhaka,Nairobi,Johannesburg,Durban,Cape Town,Port Louis"
}
COUNTRIES={
"UK & Europe":"UK,UK,UK,UK,UK,UK,UK,UK,France,France,Germany,Germany,Germany,Germany,Netherlands,Netherlands,Belgium,Ireland,Spain,Spain,Italy,Italy,Switzerland,Sweden,Denmark",
"Australia & New Zealand":"Australia,Australia,Australia,Australia,Australia,Australia,Australia,New Zealand,New Zealand,New Zealand",
"Middle East":"UAE,UAE,UAE,UAE,UAE,Qatar,Oman,Bahrain,Kuwait,Saudi Arabia,Saudi Arabia,Saudi Arabia,Saudi Arabia,Jordan,Lebanon",
"Rest of world":"Singapore,Malaysia,Malaysia,Malaysia,Thailand,Indonesia,Philippines,Hong Kong,Taiwan,Japan,Japan,South Korea,Sri Lanka,Nepal,Bangladesh,Kenya,South Africa,South Africa,South Africa,Mauritius"
}
def generate(seed=42):
    rng=random.Random(seed)
    cities=[]; theaters=[]
    for region,(count,total) in REGIONS.items():
        names=CATALOG[region].split(",")
        assert len(names)==count
        countries=COUNTRIES.get(region,",".join([region if region in ("USA","Canada") else "India"]*count)).split(",")
        assert len(countries)==count
        base,extra=divmod(total,count)
        for i,(name,country) in enumerate(zip(names,countries)):
            n=base+(i<extra)
            cid=f"city-{len(cities)+1:03}"
            capacity=0
            for j in range(n):
                seats=rng.choice([100,150,200,250])
                capacity+=seats*4
                theaters.append(dict(id=f"{cid}-{j+1}",city_id=cid,seats=seats,shows=4,owner="market"))
            cities.append(dict(id=cid,name=name,country=country,region=region,capacity=capacity,
                demand=round(capacity*rng.uniform(.45,1.15)),investment_cost=round(rng.uniform(100,900)),
                annual_growth=rng.uniform(.01,.05),genre_preferences={g:round(rng.uniform(.8,1.2),2) for g in ("Action","Comedy","Romance","Thriller","Drama")}))
    assert len(cities)==220 and len(theaters)==2600
    return cities,theaters

if __name__=="__main__":
    import json
    c,t=generate()
    print(json.dumps(dict(cities=c,theaters=t),ensure_ascii=False))
