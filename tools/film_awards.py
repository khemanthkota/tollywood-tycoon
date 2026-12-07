"""Reference awards and career history; scores normalized to 0..1."""
import unittest

def annual_awards(movies, year, categories):
    eligible=[m for m in movies if m["year"]==year]
    if len({m["id"] for m in eligible})!=len(eligible): raise ValueError("Duplicate movie")
    awards=[]
    for category,craft in categories.items():
        candidates=[]
        for m in eligible:
            for entry in m["credits"]:
                if entry["craft"]!=craft: continue
                score=entry["score"]
                if not 0<=score<=1: raise ValueError("Invalid score")
                candidates.append((score,m["id"],entry["person"]))
        if candidates:
            candidates.sort(key=lambda x:(-x[0],x[1],x[2]))
            score,movie,person=candidates[0]
            awards.append(dict(id=f"{year}:{category}",year=year,category=category,movie=movie,person=person,score=score,nominees=candidates[:5]))
    return awards

def history(movies, awards, person):
    films=[m["id"] for m in movies if any(c["person"]==person for c in m["credits"])]
    wins=[a for a in awards if a["person"]==person]
    return dict(films=films,wins=wins)

def unlock(earned, claimed, rewards):
    new=sorted(set(earned)-set(claimed))
    return dict(new=new,claimed=sorted(set(claimed)|set(new)),rewards=[rewards[k] for k in new if k in rewards])

def award_news(awards):
    return [dict(id=a["id"],headline=f'{a["person"]} wins {a["category"]}',movie=a["movie"]) for a in awards]

class Tests(unittest.TestCase):
    def test_artistic(self):
        movies=[dict(id="flop",year=1,credits=[dict(craft="actor",person="A",score=.9)]),dict(id="hit",year=1,credits=[dict(craft="actor",person="B",score=.7)])]
        self.assertEqual(annual_awards(movies,1,{"Best Actor":"actor"})[0]["movie"],"flop")
    def test_unlock(self):
        self.assertEqual(unlock(["first"],["first"],{"first":100})["rewards"],[])
if __name__=="__main__":
    unittest.main()
