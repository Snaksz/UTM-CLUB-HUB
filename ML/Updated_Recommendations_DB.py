import pandas as pd
import numpy as np
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.linear_model import LogisticRegression

import asyncio

from db import AsyncDatabase
import configparser
from psycopg.rows import dict_row

class Recommender:
    """
    Recommender class that uses a trained Logistic Regression model
    and TF-IDF vectorizer to recommend unseen posts to users based on past likes.
    """

    def __init__(self, vectorizer, classifier, post_lookup, user_likes, post_ids):
        self.vectorizer = vectorizer
        self.classifier = classifier
        self.post_lookup = post_lookup
        self.user_likes = user_likes
        self.post_ids = post_ids

    def recommend(self, user_id: int, top_n: int = 10, show_content: bool = True):
        liked_posts = set(self.user_likes[user_id])
        unseen_post_ids = [pid for pid in self.post_ids if pid not in liked_posts]

        unseen_texts = [self.post_lookup[post_id] for post_id in unseen_post_ids]
        X_unseen = self.vectorizer.transform(unseen_texts)
        probs = self.classifier.predict_proba(X_unseen)[:, 1]

        # Pair post_ids with their scores
        unseen_with_scores = list(zip(unseen_post_ids, probs))

        # Shuffle the entire list randomly
        np.random.shuffle(unseen_with_scores)

        # Take top_n random posts
        selected = unseen_with_scores[:top_n]

        top_post_ids = [post_id for post_id, _ in selected]

        if show_content:
            for pid in top_post_ids:
                print(f"Post ID: {pid}")
                print(self.post_lookup[pid])
                print('-' * 40)

        return top_post_ids


# Replace with your actual DB connection string
# DB_CONNECTION_STRING = "postgresql://your_user:your_password@localhost:5432/your_db"

async def train_recommender_from_db(min_likes: int = 1) -> Recommender:
    async with AsyncDatabase() as cur:
        cur.row_factory = dict_row

        query = "SELECT post_id, user_id, content FROM posts WHERE NOT redacted"
        posts = await cur.execute(query)
        posts = await posts.fetchall()
        print(f"Fetched {len(posts)} posts from DB.")
        for i, post in enumerate(posts[:1]):
            print(f"Post {i}: ID={post['post_id']} | Content={repr(post['content'])}")


        query = f"SELECT user_id, array_agg(post_id) as post_ids FROM likes GROUP BY user_id"
        user_likes = await (await cur.execute(query)).fetchall()
        user_likes = {d['user_id']: d['post_ids'] for d in user_likes}
        eligible_users = [uid for uid, liked in user_likes.items() if len(liked) >= min_likes]

        if not eligible_users:
            raise ValueError("No users with enough likes to train a model.")

        sample_user = eligible_users[0]

        liked_posts = set(user_likes[sample_user])

        # query = "SELECT post_id FROM likes WHERE user_id = %d"
        # liked_posts = await (await cur.execute(query, (sample_user['user_id'],))).fetchall()

    post_ids = [post['post_id'] for post in posts]
    post_lookup = {post['post_id'] : post['content'] for post in posts}


    # print("Building user-like relationships...")
    # user_likes = likes.groupby('user_id')['post_id'].apply(set).to_dict()
    # post_lookup = posts.set_index('post_id')
    # post_ids = posts['post_id'].tolist()

    # print("Selecting a user with enough likes to train on...")
    # eligible_users = [uid for uid, liked in user_likes.items() if len(liked) >= min_likes]
    # if not eligible_users:
    #    raise ValueError("No users with enough likes to train a model.")

    # sample_user = eligible_users[0]
    # liked_posts = user_likes.get(sample_user, set())

    print(f"Training model using user_id={sample_user} with {len(liked_posts)} likes.")
    y = [1 if pid in liked_posts else 0 for pid in post_ids]

    print("Running TF-IDF vectorization...")

    # Filter out posts with empty or invalid content
    valid_posts = [(pid, content, label) for pid, content, label in
                   zip(post_ids, [post['content'] for post in posts], y) if content and content.strip()]
    if not valid_posts:
        raise ValueError("No valid post content found for TF-IDF training.")

    post_ids, contents, y = zip(*valid_posts)
    vectorizer = TfidfVectorizer(max_features=1000)
    X_all = vectorizer.fit_transform(contents)
    y = np.array(y)

    print("Balancing dataset...")
    pos_idx = np.where(y == 1)[0]
    neg_idx = np.where(y == 0)[0]
    neg_sample = np.random.choice(neg_idx, size=min(len(pos_idx) * 4, len(neg_idx)), replace=False)
    all_idx = np.concatenate([pos_idx, neg_sample])
    X_train = X_all[all_idx]
    y_train = y[all_idx]

    print("Training Logistic Regression model...")
    clf = LogisticRegression(max_iter=1000)
    clf.fit(X_train, y_train)

    print("Training complete. Recommender is ready.")
    return Recommender(vectorizer, clf, post_lookup, user_likes, post_ids)



async def main():
    x = await train_recommender_from_db()
    print(x.recommend(6))

if __name__ == "__main__":
    asyncio.run(main())
