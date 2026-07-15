# 批量替换HTML文件中的tech-style.css为white-style.css，并移除粒子效果代码
$files = @("product.html", "quality.html", "source.html", "stats.html", "system.html", "trace.html", "warning.html")

foreach ($file in $files) {
    $filePath = "d:\开发包\AgriculturalProductCode\src\main\resources\static\$file"
    if (Test-Path $filePath) {
        # 读取文件内容
        $content = Get-Content $filePath -Raw -Encoding UTF8
        
        # 替换tech-style.css为white-style.css
        $content = $content -replace 'tech-style.css', 'white-style.css'
        
        # 移除粒子效果代码
        $content = $content -replace [regex]::Matches('(?s)// 创建粒子效果.*?createParticles\(\);', [Multiline]::'')
        
        # 写回文件
        Set-Content -Path $filePath -Value $content -Encoding UTF8 -NoNewline
        Write-Host "已更新: $file"
    } else {
        Write-Host "文件不存在: $filePath"
    }
}

Write-Host "批量更新完成！"
