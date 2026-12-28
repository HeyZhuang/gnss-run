/**
 * 百度地图 JS API（GL 版）加载器
 *
 * AK 通过环境变量注入，不写进源码：
 *   VITE_BAIDU_MAP_AK=浏览器端AK（需在百度控制台配置 Referer 白名单）
 *   VITE_BAIDU_MAP_SECURITY_CODE=安全密钥（控制台「应用设置」里获取，可选）
 */
declare global {
  interface Window {
    BMapGL?: any;
  }
}

let loadingPromise: Promise<void> | null = null;

export function loadBaiduMap(): Promise<void> {
  if (window.BMapGL) {
    return Promise.resolve();
  }
  if (loadingPromise) {
    return loadingPromise;
  }
  const ak = import.meta.env.VITE_BAIDU_MAP_AK as string | undefined;
  if (!ak) {
    return Promise.reject(new Error("未配置 VITE_BAIDU_MAP_AK，无法加载百度地图"));
  }
  const securityCode = import.meta.env.VITE_BAIDU_MAP_SECURITY_CODE as string | undefined;
  if (securityCode) {
    // 官方安全密钥方式：在脚本加载前挂到全局
    (window as any).__securityJsCode = securityCode;
  }

  loadingPromise = new Promise<void>((resolve, reject) => {
    const callbackName = `__bmapglReady_${Date.now()}`;
    (window as any)[callbackName] = () => {
      resolve();
    };
    const script = document.createElement("script");
    script.type = "text/javascript";
    script.async = true;
    script.src = `https://api.map.baidu.com/api?type=webgl&v=1.0&ak=${ak}&callback=${callbackName}`;
    script.onerror = () => {
      loadingPromise = null;
      reject(new Error("百度地图 JS API 加载失败，请检查网络或 AK 配置"));
    };
    document.head.appendChild(script);
  });
  return loadingPromise;
}

/** 半正矢距离（米），与后端算法保持一致 */
export function haversine(lat1: number, lng1: number, lat2: number, lng2: number): number {
  const R = 6371000;
  const dLat = ((lat2 - lat1) * Math.PI) / 180;
  const dLng = ((lng2 - lng1) * Math.PI) / 180;
  const a =
    Math.sin(dLat / 2) ** 2 +
    Math.cos((lat1 * Math.PI) / 180) * Math.cos((lat2 * Math.PI) / 180) * Math.sin(dLng / 2) ** 2;
  return 2 * R * Math.asin(Math.min(1, Math.sqrt(a)));
}
