import os
import shutil
import subprocess
import filecmp
import glob

def clean_dir(directory):

    if os.path.exists(directory):
        shutil.rmtree(directory)
    os.makedirs(directory)

def main():

    # Step 1: Clean

    print("===== Step 1: Clean =====")
    clean_dir("bin")
    clean_dir("output")
    print("Clean finished")


    # Step 2: Compile

    print("===== Step 2: Compile =====")

    # 查找 src 目录下所有的 .java 文件
    java_files = [f for f in glob.glob("src/**/*.java", recursive=True)]

    if not java_files:
        print("Error: No .java files found in src/ directory.")
        return

    # 执行 javac 编译命令，将编译后的 .class 文件放入 bin 目录
    compile_cmd = ["javac", "-encoding", "utf-8", "-d", "bin"] + java_files
    result = subprocess.run(compile_cmd, capture_output=True, text=True, encoding='utf-8', errors='ignore')

    if result.returncode != 0:
        print("Compile failed!")
        print(result.stderr)
        return

    print("Compile finished")


    # Step 3: Compress

    print("===== Step 3: Compress =====")

    # 获取 testcases 目录下的所有文件
    if not os.path.exists("testcase"):
        print("Error: testcase/ directory not found.")
        return

    test_files = os.listdir("testcase")

    for filename in test_files:
        input_path = os.path.join("testcase", filename)
        output_path = os.path.join("output", filename + ".huff")

        print(f"Compressing {input_path}")
        compress_cmd = ["java", "-Dfile.encoding=UTF-8", "-cp", "bin", "compressor", input_path, output_path]
        result = subprocess.run(compress_cmd, capture_output=True, text=True, encoding='utf-8', errors='ignore')
        if result.stdout:
            print(result.stdout.strip())


    # Step 4: Decompress

    print("===== Step 4: Decompress =====")

    for filename in test_files:
        huff_path = os.path.join("output", filename + ".huff")
        decoded_path = os.path.join("output", "decoded_" + filename)

        # 严格按照作业要求的格式输出日志
        print(f"Decompressing {huff_path} to output{os.sep}decoded_{filename}")

        decompress_cmd = ["java", "-Dfile.encoding=UTF-8", "-cp", "bin", "decompressor", huff_path, decoded_path]
        result = subprocess.run(decompress_cmd, capture_output=True, text=True, encoding='utf-8', errors='ignore')
        if result.stdout:
            print(result.stdout.strip())


    # Step 5: Verification

    print("===== Step 5: Verification =====")

    # 逐字节比对原文件和解压后的文件
    for filename in test_files:
        orig_path = os.path.join("testcase", filename)
        decoded_path = os.path.join("output", "decoded_" + filename)

        if not os.path.exists(decoded_path):
            print(f"[Fail] {filename} vs decoded_{filename} (Decoded file missing)")
            continue


        is_identical = filecmp.cmp(orig_path, decoded_path, shallow=False)

        if is_identical:
            print(f"[Pass] {filename} vs decoded_{filename}")
        else:
            print(f"[Fail] {filename} vs decoded_{filename}")

    print("===== DONE =====")

if __name__ == "__main__":
    main()