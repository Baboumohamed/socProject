FROM nginx:stable-alpine
COPY frontend/index.html frontend/styles.css /usr/share/nginx/html/
COPY frontend/js /usr/share/nginx/html/js
COPY frontend/nginx.conf /etc/nginx/conf.d/default.conf
HEALTHCHECK --interval=15s --timeout=3s --start-period=15s --retries=3 CMD wget -q -O /dev/null http://127.0.0.1:80/ || exit 1
