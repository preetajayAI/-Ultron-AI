# ULTRON AI — Termux से APK बनाने का तरीका

APK GitHub के सर्वर पर बनेगी (फ्री)। फ़ोन पर सीधे Android बिल्ड अक्सर aapt2 एरर देता है।

## 1. Termux (F-Droid वाला) और GitHub अकाउंट
ULTRON.zip को Download फ़ोल्डर में रखें, फिर एक-एक लाइन चलाएँ:

    pkg update && pkg install git gh unzip
    termux-setup-storage
    unzip ~/storage/downloads/ULTRON.zip -d ~
    cd ~/ultron
    gh auth login
    gh auth setup-git
    git config --global user.name "आपका नाम"
    git config --global user.email "आपकी ईमेल"
    git init -b main
    git add .
    git commit -m "ULTRON"
    gh repo create ultron-ai --private --source=. --push

## 2. APK डाउनलोड
    gh run watch
    gh run download -n ultron-apk -D ~/storage/downloads
फिर Download में app-debug.apk खोलकर इंस्टॉल करें।

बिल्ड फेल हो तो: `gh run view --log-failed` का आउटपुट Claude को भेजें।

## 3. Gemini API key
aistudio.google.com/apikey से key बनाकर ऐप की सेटिंग में डालें।
key कोड में या GitHub पर कभी न डालें। फ्री लिमिट और रेट बदलते रहते हैं।

## 4. इस्तेमाल
- ऑर्ब दबाएँ और बोलें: "YouTube पर अरिजीत के गाने खोजो", "सुबह 6 बजे अलार्म लगाओ"
- "स्क्रीन शेयर" दबाएँ, अनुमति दें (पूरी स्क्रीन चुनें)। लाल रिंग आएगी। दबाकर पूछें: "इसमें क्या लिखा है?"
- बंद करने के लिए नोटिफ़िकेशन दबाएँ
- आवाज़ और भारी करनी हो: सेटिंग में स्लाइडर बाएँ करें। फ़ोन की Text-to-speech सेटिंग में Google की पुरुष आवाज़ चुनें।

## बदलाव करने के बाद
    git add . && git commit -m "update" && git push

## ध्यान दें
स्क्रीन शेयर में सवाल पूछने पर स्क्रीन की फोटो Google (Gemini) को जाती है।
पासवर्ड या बैंक वाली स्क्रीन पर न पूछें।
