import pandas as pd

# Load the training dataset
train_df = pd.read_parquet("0000 (1).parquet")

# Display column names
print("Columns in dataset:", train_df.columns)

# Show the first few rows
print(train_df.head())
