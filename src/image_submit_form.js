import React, { useState } from 'react';

const ImageSubmissionForm = () => {
  const [selectedImage, setSelectedImage] = useState(null);
  const [preview, setPreview] = useState('');

  // Handle image selection
  const handleImageChange = (e) => {
    const file = e.target.files[0];
    if (file) {
      setSelectedImage(file);

      // Generate a preview of the image
      const reader = new FileReader();
      reader.onloadend = () => {
        setPreview(reader.result);
      };
      reader.readAsDataURL(file);
    }
  };

  // Handle form submission
  const handleSubmit = (e) => {
    e.preventDefault();

    if (!selectedImage) {
      alert('Please select an image before submitting.');
      return;
    }

    // Create a FormData object for submission
    const formData = new FormData();
    formData.append('image', selectedImage);

    // Example: Sending formData to an API endpoint
    fetch('/UTMClubHub/FileServlet', {
      method: 'POST',
      body: formData,
    })
      .then((response) => response.json())
      .then((data) => {
        alert('Image uploaded successfully!');
        console.log(data);
        setSelectedImage(null);
        setPreview('');
      })
      .catch((error) => {
        console.error('Error uploading image:', error);
        alert('Failed to upload the image.');
      });
  };

  return (
    <div style={{ maxWidth: '400px', margin: 'auto' }}>
      <h2>Image Submission Form</h2>
      <form onSubmit={handleSubmit}>
        <div style={{ marginBottom: '15px' }}>
          <label htmlFor="imageInput">Select an image:</label>
          <input
            type="file"
            id="imageInput"
            accept="image/*"
            onChange={handleImageChange}
          />
        </div>
        {preview && (
          <div style={{ marginBottom: '15px' }}>
            <p>Image Preview:</p>
            <img
              src={preview}
              alt="Selected"
              style={{ width: '100%', maxHeight: '200px', objectFit: 'cover' }}
            />
          </div>
        )}
        <button type="submit" style={{ padding: '10px 20px', fontSize: '16px' }}>
          Submit
        </button>
      </form>
    </div>
  );
};

export default ImageSubmissionForm;