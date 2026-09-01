# Bio AI Service Dockerfile
# 多阶段构建

# ====== 构建阶段 ======
FROM python:3.11-slim-bookworm AS builder

ARG APT_MIRROR=
ARG PIP_INDEX_URL=
ARG PIP_EXTRA_INDEX_URL=
ARG TORCH_WHEEL_URL=https://download.pytorch.org/whl/cpu/torch-2.9.1%2Bcpu-cp311-cp311-manylinux_2_28_x86_64.whl
ARG TORCHVISION_WHEEL_URL=https://download.pytorch.org/whl/cpu/torchvision-0.24.1%2Bcpu-cp311-cp311-manylinux_2_28_x86_64.whl

WORKDIR /app

# 安装构建依赖
RUN if [ -n "$APT_MIRROR" ]; then \
        sed -i "s|http://deb.debian.org/debian-security|${APT_MIRROR}/debian-security|g; s|http://deb.debian.org/debian|${APT_MIRROR}/debian|g" /etc/apt/sources.list.d/debian.sources; \
    fi \
    && apt-get update && apt-get install -y --no-install-recommends \
    ca-certificates \
    curl \
    build-essential \
    && rm -rf /var/lib/apt/lists/*

# 复制依赖文件
COPY requirements.txt .

# 安装Python依赖到虚拟环境
RUN python -m venv /opt/venv
ENV PATH="/opt/venv/bin:$PATH"
RUN if [ -n "$PIP_INDEX_URL" ]; then pip config set global.index-url "$PIP_INDEX_URL"; fi \
    && if [ -n "$PIP_EXTRA_INDEX_URL" ]; then pip config set global.extra-index-url "$PIP_EXTRA_INDEX_URL"; fi \
    && printf "setuptools<81\n" > /tmp/pip-build-constraints.txt \
    && pip install --no-cache-dir --upgrade pip "setuptools<81" wheel

RUN mkdir -p /tmp/torch-wheels \
    && curl --fail --location --retry 20 --retry-delay 5 --retry-all-errors --connect-timeout 30 --continue-at - \
        --output /tmp/torch-wheels/torch-2.9.1+cpu-cp311-cp311-manylinux_2_28_x86_64.whl "$TORCH_WHEEL_URL" \
    && curl --fail --location --retry 20 --retry-delay 5 --retry-all-errors --connect-timeout 30 --continue-at - \
        --output /tmp/torch-wheels/torchvision-0.24.1+cpu-cp311-cp311-manylinux_2_28_x86_64.whl "$TORCHVISION_WHEEL_URL" \
    && pip install --no-cache-dir /tmp/torch-wheels/*.whl \
    && rm -rf /tmp/torch-wheels

RUN PIP_CONSTRAINT=/tmp/pip-build-constraints.txt PIP_BUILD_CONSTRAINT=/tmp/pip-build-constraints.txt \
    pip install --no-cache-dir --retries 10 --timeout 120 -r requirements.txt


# ====== 运行阶段 ======
FROM python:3.11-slim-bookworm AS runner

ARG APT_MIRROR=

WORKDIR /app

# 安装运行时依赖
RUN if [ -n "$APT_MIRROR" ]; then \
        sed -i "s|http://deb.debian.org/debian-security|${APT_MIRROR}/debian-security|g; s|http://deb.debian.org/debian|${APT_MIRROR}/debian|g" /etc/apt/sources.list.d/debian.sources; \
    fi \
    && apt-get update && apt-get install -y --no-install-recommends \
    # WeasyPrint依赖
    libpango-1.0-0 \
    libpangocairo-1.0-0 \
    libgdk-pixbuf-2.0-0 \
    libffi-dev \
    shared-mime-info \
    # 中文字体支持 (Chinese font support for matplotlib)
    fonts-noto-cjk \
    fonts-wqy-zenhei \
    fonts-wqy-microhei \
    fontconfig \
    # 清理
    && rm -rf /var/lib/apt/lists/* \
    && fc-cache -fv

# 从构建阶段复制虚拟环境
COPY --from=builder /opt/venv /opt/venv
ENV PATH="/opt/venv/bin:$PATH"

# 复制应用代码
COPY app/ ./app/
COPY templates/ ./templates/

# 更新字体缓存
RUN fc-cache -fv

# 创建matplotlib配置目录并设置中文字体
RUN mkdir -p /app/.config/matplotlib && \
    echo "font.family: sans-serif" > /app/.config/matplotlib/matplotlibrc && \
    echo "font.sans-serif: Noto Sans CJK SC, WenQuanYi Zen Hei, WenQuanYi Micro Hei, SimHei, sans-serif" >> /app/.config/matplotlib/matplotlibrc && \
    echo "axes.unicode_minus: False" >> /app/.config/matplotlib/matplotlibrc

# 创建非root用户
RUN useradd -m -u 1000 appuser && \
    chown -R appuser:appuser /app /app/.config
USER appuser

# 设置matplotlib环境变量
ENV MPLCONFIGDIR=/app/.config/matplotlib

# 暴露端口
EXPOSE 8000

# 健康检查
HEALTHCHECK --interval=30s --timeout=10s --start-period=5s --retries=3 \
    CMD python -c "import httpx; httpx.get('http://localhost:8000/ai-api/v1/health')" || exit 1

# 启动命令
CMD ["uvicorn", "app.main:app", "--host", "0.0.0.0", "--port", "8000"]
