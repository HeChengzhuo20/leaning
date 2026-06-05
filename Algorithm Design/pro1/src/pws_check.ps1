# pws_check.ps1
javac -encoding UTF-8 GenerateGaleShapleyData.java Gale_Shapley.java brute_force.java fi_o.java

# Single test
java GenerateGaleShapleyData > data.in

Get-Content data.in | java Gale_Shapley | Out-File output_custom.out -Encoding UTF8
Get-Content data.in | java brute_force | Out-File output_standard.out -Encoding UTF8

if (Compare-Object (Get-Content output_custom.out) (Get-Content output_standard.out)) {
    Write-Host "Test Failed" -ForegroundColor Red
} else {
    Write-Host "Test Passed" -ForegroundColor Green
}

# Batch testing (5 cases)
1..5 | ForEach-Object {
    # 同理，加上 > 生成每组的测试文件
    java GenerateGaleShapleyData > "data_${_}.in"

    Get-Content "data_${_}.in" | java Gale_Shapley | Out-File "output_custom_${_}.out" -Encoding UTF8
    Get-Content "data_${_}.in" | java brute_force | Out-File "output_standard_${_}.out" -Encoding UTF8

    if (Compare-Object (Get-Content "output_custom_${_}.out") (Get-Content "output_standard_${_}.out")) {
        Write-Host "Case ${_}: Failed" -ForegroundColor Red
    } else {
        Write-Host "Case ${_}: Passed" -ForegroundColor Green
    }
}