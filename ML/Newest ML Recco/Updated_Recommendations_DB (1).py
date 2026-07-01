
import pandas as pd
import numpy as np
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.linear_model import LogisticRegression
from sqlalchemy import create_engine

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
        """
        Recommend top N unseen posts for a given user_id.
        """
        liked_posts = self.user_likes.get(user_id, set())
        unseen_post_ids = [pid for pid in self.post_ids if pid not in liked_posts]

        unseen_texts = self.post_lookup.loc[unseen_post_ids, 'content']
        X_unseen = self.vectorizer.transform(unseen_texts)
        probs = self.classifier.predict_proba(X_unseen)[:, 1]

        top_indices = np.argsort(probs)[-top_n:][::-1]
        top_post_ids = [unseen_post_ids[i] for i in top_indices]

        if show_content:
            for pid in top_post_ids:
                print(f"Post ID: {pid}")
                print(self.post_lookup.loc[pid, 'content'])
                print('-' * 40)

        return top_post_ids

# Replace with your actual DB connection string
DB_CONNECTION_STRING = "postgresql://your_user:your_password@localhost:5432/your_db"

def train_recommender_from_db(min_likes: int = 5):
    print("Connecting to database...")
    engine = create_engine(DB_CONNECTION_STRING)

    print("Loading data from DB...")
    posts = pd.read_sql("""
        SELECT post_id, user_id, content
        FROM posts
        WHERE NOT moderated AND NOT redacted
    """, engine)

    likes = pd.read_sql("""
        SELECT user_id, post_id
        FROM likes
    """, engine)

    print("Building user-like relationships...")
    user_likes = likes.groupby('user_id')['post_id'].apply(set).to_dict()
    post_lookup = posts.set_index('post_id')
    post_ids = posts['post_id'].tolist()

    print("Selecting a user with enough likes to train on...")
    eligible_users = [uid for uid, liked in user_likes.items() if len(liked) >= min_likes]
    if not eligible_users:
        raise ValueError("No users with enough likes to train a model.")

    sample_user = eligible_users[0]
    liked_posts = user_likes.get(sample_user, set())

    print(f"Training model using user_id={sample_user} with {len(liked_posts)} likes.")
    y = [1 if pid in liked_posts else 0 for pid in post_ids]

    print("Running TF-IDF vectorization...")
    vectorizer = TfidfVectorizer(max_features=1000)
    X_all = vectorizer.fit_transform(posts['content'])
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
