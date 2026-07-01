import pandas as pd
import numpy as np
import pickle
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.linear_model import LogisticRegression
from sklearn.utils import shuffle

# -----------------------------
# CONFIGURATION
# -----------------------------
POSTS_CSV = "posts.csv"
LIKES_CSV = "likes.csv"
PICKLE_OUTPUT = "recommender.pkl"
NUM_NEGATIVE_SAMPLES_PER_POSITIVE = 4
TFIDF_MAX_FEATURES = 1000
RANDOM_SEED = 42

# -----------------------------
# LOAD DATA
# -----------------------------
print("oading posts and likes...")
posts = pd.read_csv(POSTS_CSV)[['post_id', 'content']]
likes = pd.read_csv(LIKES_CSV)[['user_id', 'post_id']]

# -----------------------------
# BUILD USER → LIKED POSTS MAP
# -----------------------------
print("Building user-like relationships...")
user_likes = likes.groupby('user_id')['post_id'].apply(set).to_dict()
post_lookup = posts.set_index('post_id')
post_id_list = posts['post_id'].tolist()

# -----------------------------
# BUILD TRAINING DATA FOR ONE USER
# -----------------------------
print("Selecting a user for training...")
user_ids_with_likes = [uid for uid, liked in user_likes.items() if len(liked) >= 5]
if not user_ids_with_likes:
    raise ValueError("Not enough users with sufficient liked posts.")

sample_user = user_ids_with_likes[0]
liked_posts = user_likes[sample_user]

# Create labels: 1 = liked by user, 0 = not liked
print(f"Creating label vector for user_id={sample_user}")
y_full = [1 if pid in liked_posts else 0 for pid in post_id_list]

# -----------------------------
# TF-IDF VECTORIZATION
# -----------------------------
print("Vectorizing post content...")
vectorizer = TfidfVectorizer(max_features=TFIDF_MAX_FEATURES)
X_all = vectorizer.fit_transform(posts['content'])

# -----------------------------
# BALANCE DATASET (Downsample negatives)
# -----------------------------
print("⚖Balancing dataset...")
X_all, y_full = shuffle(X_all, y_full, random_state=RANDOM_SEED)
y_full = np.array(y_full)

pos_idx = np.where(y_full == 1)[0]
neg_idx = np.where(y_full == 0)[0]
neg_sample = np.random.choice(neg_idx, size=min(len(pos_idx) * NUM_NEGATIVE_SAMPLES_PER_POSITIVE, len(neg_idx)), replace=False)
balanced_idx = np.concatenate([pos_idx, neg_sample])

X_train = X_all[balanced_idx]
y_train = y_full[balanced_idx]

# -----------------------------
# TRAIN MODEL
# -----------------------------
print("Training Logistic Regression model...")
clf = LogisticRegression(max_iter=1000)
clf.fit(X_train, y_train)

# -----------------------------
# SAVE MODEL COMPONENTS TO PICKLE
# -----------------------------
print(f"Saving trained model to {PICKLE_OUTPUT}...")
model_bundle = {
    "vectorizer": vectorizer,
    "classifier": clf,
    "post_lookup": post_lookup,
    "user_likes": user_likes,
    "post_id_list": post_id_list
}

with open(PICKLE_OUTPUT, "wb") as f:
    pickle.dump(model_bundle, f)

print("Recommender model training complete and saved.")
