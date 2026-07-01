import pandas as pd
import numpy as np
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.linear_model import LogisticRegression
from sklearn.utils import shuffle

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

        Parameters:
        - user_id (int): The ID of the user
        - top_n (int): Number of recommendations to return
        - show_content (bool): Whether to print content of recommendations

        Returns:
        - List of post_ids recommended for the user
        """
        liked = self.user_likes.get(user_id, set())
        unseen_post_ids = [pid for pid in self.post_ids if pid not in liked]

        if not unseen_post_ids:
            print(f"No unseen posts for user {user_id}.")
            return []

        unseen_texts = self.post_lookup.loc[unseen_post_ids]['content'].tolist()
        unseen_vectors = self.vectorizer.transform(unseen_texts)
        scores = self.classifier.predict_proba(unseen_vectors)[:, 1]

        top_indices = scores.argsort()[::-1][:top_n]
        recommended_ids = [unseen_post_ids[i] for i in top_indices]

        if show_content:
            print(f"\nTop {top_n} Recommendations for User {user_id}:\n")
            for i, pid in enumerate(recommended_ids):
                content = self.post_lookup.loc[pid]['content']
                print(f"{i+1}. Post ID: {pid}")
                print(f"   Content: {content[:200]}{'...' if len(content) > 200 else ''}\n")

        return recommended_ids

def train_recommender(posts_path: str, likes_path: str, min_likes: int = 5):
    """
    Train the recommender model using posts and likes data.

    Parameters:
    - posts_path (str): Path to the posts.csv file
    - likes_path (str): Path to the likes.csv file
    - min_likes (int): Minimum number of likes a user must have to train on

    Returns:
    - Trained Recommender instance
    """

    print("Loading data...")
    posts = pd.read_csv(posts_path)
    likes = pd.read_csv(likes_path)

    # Filter out moderated or redacted content
    posts = posts[(~posts['moderated']) & (~posts['redacted'])]
    posts = posts[['post_id', 'user_id', 'content']]  # focus on relevant columns

    likes = likes[['user_id', 'post_id']]

    print("Building user-like relationships...")
    user_likes = likes.groupby('user_id')['post_id'].apply(set).to_dict()
    post_lookup = posts.set_index('post_id')
    post_ids = posts['post_id'].tolist()

    # Choose a user to train the model on (this can be generalized later)
    print("Selecting a user with enough likes to train on...")
    eligible_users = [uid for uid, liked in user_likes.items() if len(liked) >= min_likes]
    if not eligible_users:
        raise ValueError("No users with enough likes to train a model.")

    sample_user = eligible_users[0]
    liked_posts = user_likes.get(sample_user, set())

    print(f"Training model using user_id={sample_user} with {len(liked_posts)} likes.")

    # Create label vector: 1 if user liked, else 0
    y = [1 if pid in liked_posts else 0 for pid in post_ids]

    # Vectorize post content
    print("Running TF-IDF vectorization...")
    vectorizer = TfidfVectorizer(max_features=1000)
    X_all = vectorizer.fit_transform(posts['content'])
    y = np.array(y)

    # Balance the dataset
    print("Balancing dataset...")
    pos_idx = np.where(y == 1)[0]
    neg_idx = np.where(y == 0)[0]
    neg_sample = np.random.choice(neg_idx, size=min(len(pos_idx)*4, len(neg_idx)), replace=False)
    all_idx = np.concatenate([pos_idx, neg_sample])
    X_train = X_all[all_idx]
    y_train = y[all_idx]

    # Train classifier
    print("Training Logistic Regression model...")
    clf = LogisticRegression(max_iter=1000)
    clf.fit(X_train, y_train)

    print("Training complete. Recommender is ready.")
    return Recommender(vectorizer, clf, post_lookup, user_likes, post_ids)


"""
SAMPLE USAGE OF THE MORE DYNAMIC RECOMMENDER


from train_recommender import train_recommender

# Train on current state of CSVs
recommender = train_recommender("posts.csv", "likes.csv")

# Recommend posts for user 123
recommender.recommend(user_id=123, top_n=5)


* Main limitation(s) Need to hold onto the current recommender until the next CSVs are ready to train a new one
this avoids retraining over and over without reason, but it allows for more progressing and dynamic recommendations 
overall.
"""

# Train on current state of CSVs
recommender = train_recommender("posts.csv", "likes.csv", min_likes=3)

# Recommend posts for user 123
recommender.recommend(user_id=123, top_n=5)

"""
What Does the Recommender Value When Choosing a Post?

1. First of all the model itself: 
Content-based model with TF-IDF + Logistic Regression, trained on posts that a user has liked in the past.

That means the model learns to value posts that are:

- Textually Similar to What the User Already Likes
TF-IDF (Term Frequency–Inverse Document Frequency) turns each post’s text into a weighted feature vector based on word usage.
Words that are frequent in the user's liked posts, but rare across all posts, get more weight.
The model learns to favor posts that contain those signature words or patterns.
Example: If a user often likes posts about "free food" or "study events", those phrases will start to carry more weight.

- Unseen by the User
.recommend() function removes already-liked posts.
The system only considers posts the user has not yet interacted with.
This ensures variety and prevents redundancy.

- Not Moderated or Redacted
Pre-filter out posts where:
moderated == True or redacted == True
So the model only recommends posts that are approved and appropriate for users.

- Highly Probable Likes (According to Logistic Regression)
Logistic Regression outputs a likelihood score:
“How likely is this user to like this post?”
It uses patterns from previous likes to assign a score to each unseen post, and sorts them by that.

Logic Behind our features / emphasis or weight on them:
    - Similar words/phrases -> Shows user-preferred topics and interests
    - Not already liked	-> Prevents repeat recommendations
    - Approved content only ->	Ensures moderation and appropriateness
    - Highest predicted like score -> Prioritizes most relevant new content
"""
