import pandas as pd
import random
import string
import csv
from datetime import datetime, timedelta

NUM_USERS = 1000
NUM_POSTS = 1000000
NUM_LIKES = 3000000
IMAGE_POOL = ['https://picsum.photos/200/300', 'https://placekitten.com/300/300', 'https://dummyimage.com/600x400']

def random_timestamp(start, end):
    return start + timedelta(seconds=random.randint(0, int((end - start).total_seconds())))

def load_tweet_texts(parquet_paths, limit=1000000):
    texts = []
    for path in parquet_paths:
        df = pd.read_parquet(path)
        texts.extend(df['text'].dropna().astype(str).tolist())
        if len(texts) >= limit:
            break
    return texts[:limit]

def generate_posts_from_texts(texts):
    now = datetime.now()
    last_year = now - timedelta(days=365)

    with open('posts.csv', 'w', newline='', encoding='utf-8') as csvfile:
        writer = csv.writer(csvfile)
        writer.writerow(['post_id', 'user_id', 'content', 'image_urls', 'created_at', 'modified_at', 'event_ids', 'moderated', 'redacted'])

        for post_id, content in enumerate(texts, start=1):
            user_id = random.randint(1, NUM_USERS)
            image_urls = random.choices(IMAGE_POOL, k=random.randint(0, 2))
            created_at = random_timestamp(last_year, now)
            modified_at = created_at if random.random() > 0.1 else random_timestamp(created_at, now)
            event_ids = [random.randint(1, 1000) for _ in range(random.randint(0, 3))]
            moderated = random.random() < 0.05
            redacted = random.random() < 0.02

            writer.writerow([
                post_id,
                user_id,
                content,
                '{' + ','.join(image_urls) + '}',
                created_at.isoformat(),
                modified_at.isoformat(),
                '{' + ','.join(map(str, event_ids)) + '}',
                moderated,
                redacted
            ])

def generate_likes():
    with open('likes.csv', 'w', newline='', encoding='utf-8') as csvfile:
        writer = csv.writer(csvfile)
        writer.writerow(['like_id', 'user_id', 'post_id', 'comment_id', 'created_at'])

        for like_id in range(1, NUM_LIKES + 1):
            user_id = random.randint(1, NUM_USERS)
            post_id = random.randint(1, NUM_POSTS)
            comment_id = ''
            created_at = random_timestamp(datetime.now() - timedelta(days=365), datetime.now())
            writer.writerow([like_id, user_id, post_id, comment_id, created_at.isoformat()])

if __name__ == "__main__":
    # Assuming you've downloaded both .parquet files using wget
    paths = ['0000.parquet']  # Update paths if saved differently
    print("Loading tweet data...")
    texts = load_tweet_texts(paths, limit=NUM_POSTS)
    print("Generating posts...")
    generate_posts_from_texts(texts)
    print("Generating likes...")
    generate_likes()
    print("Done!")
