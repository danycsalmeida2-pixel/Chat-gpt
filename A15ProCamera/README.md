# A15 Pro Camera

Aplicativo Android experimental para o Galaxy A15 4G, usando CameraX.

## Recursos nesta primeira versão
- Preview da câmera frontal e traseira.
- Captura de fotos em alta qualidade do sensor.
- Gravação de vídeo Full HD (a taxa real de quadros depende do sensor e da combinação de câmera).
- Controle de zoom até o limite reportado pelo aparelho.
- Verificação das capacidades declaradas pelo sensor para 60 FPS e estabilização eletrônica.
- Salvamento direto na galeria em Pictures/A15ProCamera e Movies/A15ProCamera.

## Gerar APK
O GitHub Actions compila o APK em **Actions → Build A15 Pro Camera APK**. Abra a execução mais recente e baixe o artefato **A15-Pro-Camera-debug-apk**.

## Limitações importantes
O zoom deste aplicativo é digital: ultrapassar o alcance óptico não preserva todos os detalhes. A escala máxima é a informada pela câmera do aparelho. A primeira versão consulta suporte a 60 FPS e EIS, mas a gravação CameraX usa qualidade FHD e não garante 60 FPS ou estabilização durante o vídeo em todos os firmwares. O relatório exibido no app não substitui um teste real de gravação.

APK debug é destinado a testes. Não é uma versão assinada para distribuição.
