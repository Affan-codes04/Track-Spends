# 💰 TrackSpends

Smart SMS-Based Expense Tracker for Android.

TrackSpends is an Android application that automatically reads bank transaction SMS messages, extracts transaction details, categorizes expenses, and visualizes spending insights to help users manage their finances efficiently.

---

## ✨ Features

- 📩 Automatic SMS Parsing (Real-time transaction detection)
- 🗂 Smart Expense Categorization
- 📊 Monthly Analytics Dashboard
- 🎯 Budget Management System
- 🧾 Transaction History with Filtering
- ☁️ Firebase Firestore Cloud Storage
- 🎨 Clean and Professional UI

---

## 🛠 Tech Stack

- **Language:** Java  
- **IDE:** Android Studio  
- **Database:** Firebase Firestore  
- **SMS Handling:** BroadcastReceiver  
- **UI Components:** RecyclerView, Spinner, Charts  

---

## ⚙️ How It Works

1. Listens for incoming bank SMS messages.
2. Identifies transaction-related messages.
3. Extracts:
   - Amount
   - Merchant
   - Date
   - Transaction Type (Credit/Debit)
4. Stores data in Firebase Firestore.
5. Updates dashboard analytics in real time.

---

## 🔐 Permissions Used

- READ_SMS  
- RECEIVE_SMS  
- INTERNET  

> All permissions are required strictly for transaction tracking functionality.

---

## 📌 Future Improvements

- AI-based automatic category detection  
- Advanced analytics & pie charts  
- CSV export functionality  
- Dark mode support  
- Improved SMS filtering logic  

---

## 👨‍💻 Author

**Affan Rahmathullah**  
Software Engineering Student  
VIT Vellore  

---

## 📄 License

This project is for educational purposes.
