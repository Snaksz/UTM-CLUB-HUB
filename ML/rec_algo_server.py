from fastapi import FastAPI, HTTPException
from pydantic import BaseModel
import asyncio

from Updated_Recommendations_DB import train_recommender_from_db

app = FastAPI()

class Payload(BaseModel):
    user_id: int
    top_n: int = 10

recommender = None

@app.on_event("startup")
async def startup_event():
    global recommender
    print("Training recommender model...")
    try:
        recommender = await train_recommender_from_db(min_likes=1)
        print("Recommender model loaded successfully.")
    except Exception as e:
        print(f"Failed to load recommender: {e}")

@app.post("/process")
async def process(data: Payload):
    global recommender
    if recommender is None:
        raise HTTPException(status_code=503, detail="Recommender model not ready")

    try:
        top_posts = recommender.recommend(user_id=data.user_id, top_n=data.top_n, show_content=False)
        return {"post_ids": top_posts}
    except KeyError:
        raise HTTPException(status_code=404, detail=f"No data found for user_id={data.user_id}")
    except Exception as e:
        raise HTTPException(status_code=500, detail=str(e))
