# NeuralMail – Android IMAP Email Client

##### NeuralMail is a modern, minimal, and fast Android email client built using Kotlin + Jetpack Compose and IMAP. It supports login, inbox browsing, message viewing, attachments, sending mail via SMTP, spam classification, and a fully customizable backend.

---

## 📱 About the Project

NeuralMail is designed as a clean and minimal IMAP email client for personal servers or private mail deployments.  
It includes:

- IMAP login (auto-login supported)
- Inbox + Sent mail browsing
- Reading + deleting + marking emails as unread
- Composing and sending mail with attachments
- HTML message rendering
- Spam detection via optional backend
- Smooth animations and Material 3 aesthetic

This project is meant for **learning IMAP, building email clients**, and **deploying private secure mail solutions**.

---

## 🚀 Running the Android App

1. Clone the repository.
2. Open the project in **Android Studio Ladybug or newer**.
3. Update backend configuration in:

```
app/src/main/java/com/vikash/neuralmail/backend/BackendConfig.kt
```

Example:

```kotlin
const val IMAP_HOST = "imap.yourdomain.com"
const val SMTP_HOST = "mail.yourdomain.com"
const val SPAM_API = "http://YOUR_SERVER_IP:8000/analyze"
```

4. Connect a device → **Run**.

---

## 🧠 Optional Spam Classification Backend

You can plug in a custom ML spam model.

Here is an example FastAPI backend:

```python
from fastapi import FastAPI
from pydantic import BaseModel
import joblib

model = joblib.load("spam_model.pkl")
vectorizer = joblib.load("vectorizer.pkl")

app = FastAPI()

class Email(BaseModel):
    subject: str
    body: str

@app.post("/analyze")
def analyze(email: Email):
    text = email.subject + " " + email.body
    X = vectorizer.transform([text])
    probs = model.predict_proba(X)[0][1]
    label = "spam" if probs > 0.5 else "ham"
    return {"label": label, "confidence": float(probs)}
```

Run the server:

```bash
uvicorn spam_api:app --host 0.0.0.0 --port 8000
```

---

## ⚙️ Deploy Backend as Systemd Service

Create:

```
/etc/systemd/system/spam_api.service
```

With:

```ini
[Unit]
Description=Spam API
After=network.target

[Service]
User=ubuntu
WorkingDirectory=/home/ubuntu/model
ExecStart=/home/ubuntu/model/venv/bin/python3 /home/ubuntu/model/spam_api.py
Restart=always

[Install]
WantedBy=multi-user.target
```

Enable:

```bash
sudo systemctl daemon-reload
sudo systemctl enable spam_api.service
sudo systemctl start spam_api.service
```

Check logs:

```bash
sudo journalctl -u spam_api.service -f
```

---

## 🧩 Creating Your Own Spam Model

Example training script:

```python
import pandas as pd
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.linear_model import LogisticRegression
import joblib

df = pd.read_csv("your_dataset.csv")
texts = df["text"]
labels = df["label"]

vectorizer = TfidfVectorizer()
X = vectorizer.fit_transform(texts)

model = LogisticRegression()
model.fit(X, labels)

joblib.dump(model, "spam_model.pkl")
joblib.dump(vectorizer, "vectorizer.pkl")
```

---

## 🛠 Guidelines for Self-Hosted IMAP Backend

If someone wants to build their **own backend + server**:

1. Set up a domain (`mail.example.com`).
2. Install & configure a mail stack:  
   - **Postfix** (SMTP)  
   - **Dovecot** (IMAP)  
3. Configure ports:  
   - IMAP: `993` (SSL)  
   - SMTP: `587` (STARTTLS)  
4. Set DNS records:  
   - `A` → Server IP  
   - `MX` → mail.yourdomain.com  
   - `SPF`, `DKIM`, `DMARC`  
5. Update app configuration to match your server.
6. (Optional) Deploy spam API for classification.

---

## 🎯 Use Cases

NeuralMail is ideal for:

- Private IMAP servers  
- Custom secure email deployments  
- Learning Android mail client development  
- Experimenting with spam classifiers  
- Building modern, minimal email UX in Compose  

---

## 📄 License

You may modify or self-host this project freely for personal or educational use.

