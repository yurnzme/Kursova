from datetime import datetime, timedelta
from fastapi import FastAPI, Depends, HTTPException, status
from fastapi.security import OAuth2PasswordRequestForm
from sqlalchemy.ext.asyncio import AsyncSession
from sqlalchemy.future import select
from sqlalchemy import desc, func
from typing import List
from uuid import UUID

from . import models, schemas, database, auth
from .services import analysis

app = FastAPI(title="Surge Protection System API")


@app.on_event("startup")
async def startup():
    async with database.engine.begin() as conn:
        await conn.run_sync(models.Base.metadata.create_all)



@app.post("/register", response_model=schemas.UserResponse)
async def register(user: schemas.UserCreate, db: AsyncSession = Depends(database.get_db)):
    result = await db.execute(select(models.User).where(models.User.email == user.email))
    if result.scalars().first():
        raise HTTPException(status_code=400, detail="Email already registered")

    hashed_pw = auth.get_password_hash(user.password)
    new_user = models.User(
        email=user.email,
        hashed_password=hashed_pw,
        full_name=user.full_name
    )
    db.add(new_user)
    await db.commit()
    await db.refresh(new_user)
    return new_user


@app.post("/token", response_model=schemas.Token)
async def login(form_data: OAuth2PasswordRequestForm = Depends(), db: AsyncSession = Depends(database.get_db)):
    result = await db.execute(select(models.User).where(models.User.email == form_data.username))
    user = result.scalars().first()
    if not user or not auth.verify_password(form_data.password, user.hashed_password):
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Incorrect email or password")

    access_token = auth.create_access_token(data={"sub": user.email})
    return {"access_token": access_token, "token_type": "bearer"}



@app.post("/devices/", response_model=schemas.DeviceResponse)
async def create_device(
        device: schemas.DeviceCreate,
        current_user: models.User = Depends(auth.get_current_user),
        db: AsyncSession = Depends(database.get_db)
):
    result = await db.execute(select(models.Device).where(models.Device.device_unique_id == device.device_unique_id))
    existing_device = result.scalars().first()

    if existing_device:
        if existing_device.user_id != current_user.id:
            raise HTTPException(status_code=400, detail="Device already registered by another user")
        return existing_device

    new_device = models.Device(**device.model_dump(), user_id=current_user.id)
    db.add(new_device)
    await db.commit()
    await db.refresh(new_device)
    return new_device


@app.get("/devices/", response_model=List[schemas.DeviceResponse])
async def get_my_devices(
        current_user: models.User = Depends(auth.get_current_user),
        db: AsyncSession = Depends(database.get_db)
):
    result = await db.execute(
        select(models.Device).where(models.Device.user_id == current_user.id)
    )
    return result.scalars().all()



@app.post("/devices/{device_id}/logs/", response_model=schemas.StatusResponse)
async def receive_telemetry(
        device_id: UUID,
        log: schemas.BatteryLogCreate,
        # background_tasks: BackgroundTasks, # Можна додати, якщо аналіз стане повільним
        current_user: models.User = Depends(auth.get_current_user),
        db: AsyncSession = Depends(database.get_db)
):
    result = await db.execute(
        select(models.Device).where(models.Device.id == device_id, models.Device.user_id == current_user.id)
    )
    device = result.scalars().first()

    if not device:
        raise HTTPException(status_code=404, detail="Device not found")

    await analysis.analyze_battery_data(log, device, db)

    device.last_voltage = log.voltage
    device.last_temperature = log.temperature
    device.last_level = log.level
    device.last_log_timestamp = func.now()
    device.last_seen = func.now()

    await db.commit()

    return {"status": "ok"}



@app.get("/devices/{device_id}/stats", response_model=schemas.StatsResponse)
async def get_device_stats(
        device_id: UUID,
        days: int = 7,
        current_user: models.User = Depends(auth.get_current_user),
        db: AsyncSession = Depends(database.get_db)
):
    start_date = datetime.utcnow() - timedelta(days=days)

    anomaly_count = await db.scalar(
        select(func.count(models.Anomaly.id))
        .where(models.Anomaly.device_id == device_id, models.Anomaly.detected_at >= start_date)
    )

    return {
        "min_voltage": 0,
        "max_voltage": 0,
        "avg_voltage": 0.0,
        "avg_temperature": 0.0,
        "total_anomalies": anomaly_count or 0
    }


# --- ANOMALIES LIST ---

@app.get("/devices/{device_id}/anomalies/", response_model=List[schemas.AnomalyResponse])
async def get_device_anomalies(
        device_id: UUID,
        current_user: models.User = Depends(auth.get_current_user),
        db: AsyncSession = Depends(database.get_db)
):
    result = await db.execute(
        select(models.Device).where(models.Device.id == device_id, models.Device.user_id == current_user.id)
    )
    if not result.scalars().first():
        raise HTTPException(status_code=404, detail="Device not found")

    anomalies_result = await db.execute(
        select(models.Anomaly)
        .where(models.Anomaly.device_id == device_id)
        .order_by(desc(models.Anomaly.detected_at))
    )
    return anomalies_result.scalars().all()



@app.post("/notifications/fcm-token")
async def register_fcm_token(
        token_data: schemas.FCMTokenCreate,
        current_user: models.User = Depends(auth.get_current_user),
        db: AsyncSession = Depends(database.get_db)
):
    result = await db.execute(select(models.FCMToken).where(models.FCMToken.token == token_data.token))
    existing_token = result.scalars().first()

    if existing_token:
        existing_token.user_id = current_user.id
        existing_token.updated_at = func.now()
    else:
        new_token = models.FCMToken(
            user_id=current_user.id,
            token=token_data.token,
            platform=token_data.platform
        )
        db.add(new_token)

    await db.commit()
    return {"status": "success"}


@app.put("/users/me/settings")
async def update_settings(
        settings: dict,
        current_user: models.User = Depends(auth.get_current_user),
        db: AsyncSession = Depends(database.get_db)
):
    db.add(current_user)
    if current_user.settings:
        new_settings = dict(current_user.settings)
        new_settings.update(settings)
        current_user.settings = new_settings
    else:
        current_user.settings = settings

    await db.commit()
    return current_user.settings