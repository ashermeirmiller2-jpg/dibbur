# dibbur

**dibbur** is a private, on-device Android voice dictation app inspired by Wispr Flow, built for **Yeshivish, Hebrew, and English code-switching** using your fine-tuned **Parakeet TDT 0.6B v3 (Epoch 1.5, no Portal)** model via `sherpa-onnx`.

## Features
- **Wispr Flow–style floating pill above any keyboard** (`AccessibilityService` + `SYSTEM_ALERT_WINDOW`) — floats right above Gboard, Samsung Keyboard, or SwiftKey without stealing focus.
- **Smooth animated waveform pill** — tap the dibbur pen-nib logo to expand into a live voice-reactive golden waveform, tap **Check (`✓`)** to see `tran...` while transcribing, then inject text straight at the cursor and confirm with the gold `✓` badge.
- **100% On-Device Privacy** — runs Parakeet Epoch 1.5 INT8 ONNX (`encoder.int8.onnx`, `decoder.int8.onnx`, `joiner.int8.onnx`, `tokens.txt`) offline on Android with zero cloud audio upload.
- **GitHub Automatic Updates** — checks GitHub Releases on launch and installs signed in-place APK upgrades without losing your downloaded model, History, or Custom Dictionary.

## Installing
1. Download the latest `dibbur-v*.apk` from [GitHub Releases](https://github.com/ashermeirmiller2-jpg/dibbur/releases/latest).
2. Grant **Microphone Access**, **Display over other apps**, and **dibbur Voice Dictation** in Accessibility Settings.
3. Tap **Download Model** to install **Parakeet Epoch 1.5 (Yeshivish/HE/EN)** directly on-device.

## Model Credits
- Fine-tuning: Asher Miller — *Parakeet Epoch 1.5 (no Portal)* LoRA merged into `thewh1teagle/parakeet-tdt-0.6b-v3-he`.
- Base Hebrew Parakeet TDT 0.6B v3 model: Yakov Kolani (`thewh1teagle/parakeet-tdt-0.6b-v3-he`, CC-BY-4.0) & NVIDIA NeMo.
- On-device runtime: `k2-fsa/sherpa-onnx`.
