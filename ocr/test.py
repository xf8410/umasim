import sys
import os
import cv2
import easyocr

# 从主脚本（例: main.py）导入函数
# ※若主脚本名不同，请各自改写。
try:
    from analyze import extract_training_status
except ImportError:
    print("Error: main.py から extract_training_status をインポートできませんでした。")
    print("このスクリプトは main.py と同じディレクトリに配置してください。")
    sys.exit(1)

def main():
    # 参数检查（第1个参数需要图像路径）
    if len(sys.argv) < 2:
        print("Usage: uv run test.py <画像ファイルのパス>")
        print("Example: uv run test.py WS000002.png")
        sys.exit(1)
        
    image_path = sys.argv[1]
    
    # 确认文件是否存在
    if not os.path.exists(image_path):
        print(f"Error: 指定されたファイルが見つかりません: {image_path}")
        sys.exit(1)
        
    print(f"[{image_path}] のデバッグ解析を開始します...")
    print("EasyOCRを初期化中...")
    reader = easyocr.Reader(['en'], gpu=False)
    
    # 执行解析（debug_mode=True 时生成 temp_xxx.png）
    status_data = extract_training_status(image_path, reader, debug_mode=True)
    
    if status_data:
        print("\n--- [OCR 読み取り結果] ---")
        for key, val in status_data.items():
            print(f"{key}: +{val}")

if __name__ == "__main__":
    main()
